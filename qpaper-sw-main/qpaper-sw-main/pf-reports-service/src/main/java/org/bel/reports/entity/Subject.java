package org.bel.reports.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

@Data
@Entity
@Table(name = "subjects", schema = "public")
public class Subject {

    @Id
    private Long id;

    @Column(name = "name")
    private String subjectName;
}
