package com.examcontest.qpc.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "contest_files", indexes = {
        @Index(name = "idx_contest_id", columnList = "contestId")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestFile{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contest_id", nullable = false)
    private Long contestId;

    @Column(name = "file_name", columnDefinition = "TEXT")
    private String fileName;

    @Column(name = "file_store_id", columnDefinition = "TEXT")
    private String fileStoreId;

    @Column(name = "file_size")
    private Long fileSize; // Optional: store file size in bytes

    @Column(name = "file_type", length = 100)
    private String fileType;

    @Column(length = 100)
    private String source;

    @Column(length = 100)
    private String author;

    @Column(name = "pageNum")
    private Integer pageNum;

    @CreationTimestamp
    @Column(name = "uploaded_at", nullable = false, updatable = false)
    private LocalDateTime uploadedAt;


    @Embedded
    private AuditDetails auditDetails;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contest_id", insertable = false, updatable = false)
    private Contest contest;
}