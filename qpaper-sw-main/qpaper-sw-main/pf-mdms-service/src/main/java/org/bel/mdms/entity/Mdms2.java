package org.bel.mdms.entity;

import io.hypersistence.utils.hibernate.type.json.JsonBinaryType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Type;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "pf_mdms2")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mdms2 {

    @Id
    @Column(name = "id", nullable = false, length = 250)
    private String id;  // e.g., 'abcd', 'abcd.a'

    @Column(name = "parent_id", length = 250)
    private String parentId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "is_directory", nullable = false)
    private boolean isDirectory;

    @Type(JsonBinaryType.class)
    @Column(name = "json_data", columnDefinition = "jsonb")
    private Map<String, Object> jsonData;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

}
