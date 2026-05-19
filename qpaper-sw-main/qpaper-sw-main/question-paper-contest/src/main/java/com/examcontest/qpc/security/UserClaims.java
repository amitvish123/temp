package com.examcontest.qpc.security;


import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserClaims {
    private String name;
    private String email;
    private String phNum;
    private String urn;
    private String applnNum;
    private  String rollNum;
    private Date examDate;
    private String exam;
    private String subject;
    private Integer examYear;
    private String examStage;
    private String examIdentifier;
    private Boolean isRegistered;
    private Boolean contestEligible;
    private List<PaperDetail> paperDetails;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PaperDetail {
        @JsonProperty("paper_id")
        private Integer paperId;

        @JsonProperty("paper_name")
        private String paperName;
    }
}


//1	Candidate Name	Yes
//2	Candidate Phone Number	Yes
//3	Candidate Email	Yes
//4	Candidate URN	Yes
//5	Candidate Application Number	Yes
//6	Candidate Roll Number	Yes
//7	Exam Identifier	Yes
//8	Exam Date	Yes