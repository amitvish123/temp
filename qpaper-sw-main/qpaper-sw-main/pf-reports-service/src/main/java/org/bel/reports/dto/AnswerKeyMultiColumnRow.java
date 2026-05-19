package org.bel.reports.dto;

public class AnswerKeyMultiColumnRow {

    private Integer col1QNo; private String col1Key;
    private Integer col2QNo; private String col2Key;
    private Integer col3QNo; private String col3Key;
    private Integer col4QNo; private String col4Key;
    private Integer col5QNo; private String col5Key;

    public AnswerKeyMultiColumnRow(
            Integer col1QNo, String col1Key,
            Integer col2QNo, String col2Key,
            Integer col3QNo, String col3Key,
            Integer col4QNo, String col4Key,
            Integer col5QNo, String col5Key) {
        this.col1QNo = col1QNo; this.col1Key = col1Key;
        this.col2QNo = col2QNo; this.col2Key = col2Key;
        this.col3QNo = col3QNo; this.col3Key = col3Key;
        this.col4QNo = col4QNo; this.col4Key = col4Key;
        this.col5QNo = col5QNo; this.col5Key = col5Key;
    }

    public Integer getCol1QNo() { return col1QNo; }
    public String  getCol1Key() { return col1Key; }
    public Integer getCol2QNo() { return col2QNo; }
    public String  getCol2Key() { return col2Key; }
    public Integer getCol3QNo() { return col3QNo; }
    public String  getCol3Key() { return col3Key; }
    public Integer getCol4QNo() { return col4QNo; }
    public String  getCol4Key() { return col4Key; }
    public Integer getCol5QNo() { return col5QNo; }
    public String  getCol5Key() { return col5Key; }
}