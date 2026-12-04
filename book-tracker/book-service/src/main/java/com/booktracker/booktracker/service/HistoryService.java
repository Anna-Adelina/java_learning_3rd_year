package com.booktracker.booktracker.service;

import com.booktracker.booktracker.entity.Author;
import com.booktracker.booktracker.entity.AuditRevision;
import com.booktracker.booktracker.entity.Book;
import com.booktracker.booktracker.entity.Genre;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class HistoryService {

    public record HistoryEntry(Long revision, Instant revisionTime, String changedBy,
                               String type, Map<String, Object> data) {}

    private final EntityManager em;

    @Transactional(readOnly = true)
    public List<HistoryEntry> history(Class<?> entityClass, Long id) {
        AuditReader reader = AuditReaderFactory.get(em);
        List<?> rows = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.id().eq(id))
                .getResultList();

        List<HistoryEntry> result = new ArrayList<>();
        for (Object row : rows) {
            Object[] r = (Object[]) row;          // [сутність, ревізія, тип ревізії]
            AuditRevision rev = (AuditRevision) r[1];
            RevisionType type = (RevisionType) r[2];
            result.add(new HistoryEntry(
                    rev.getId(),
                    Instant.ofEpochMilli(rev.getTimestamp()),
                    rev.getUsername(),
                    type.name(),                  // ADD / MOD / DEL
                    type == RevisionType.DEL ? Map.of() : snapshot(r[0])));
        }
        return result;
    }

    private Map<String, Object> snapshot(Object e) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (e instanceof Genre g) {
            m.put("name", g.getName());
        } else if (e instanceof Book b) {
            m.put("title", b.getTitle());
            m.put("readingStatus", b.getReadingStatus());
            m.put("totalPages", b.getTotalPages());
            m.put("pagesRead", b.getPagesRead());
            m.put("authorId", b.getAuthor() == null ? null : b.getAuthor().getId());
        } else if (e instanceof Author a) {
            m.put("firstName", a.getFirstName());
            m.put("lastName", a.getLastName());
        }
        return m;
    }
}