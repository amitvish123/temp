package org.bel.reports.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

@Entity
@Table(name = "contest_files")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ContestFile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    private String author;

    @Column(name = "contest_id")
    private Integer contestId;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "file_store_id")
    private String fileStoreId;

    @Column(name = "file_type")
    private String fileType;

    @Column(name = "page_num")
    private Integer pageNum;

    private String source;

    @Column(name = "uploaded_at")
    private Timestamp uploadedAt;
}