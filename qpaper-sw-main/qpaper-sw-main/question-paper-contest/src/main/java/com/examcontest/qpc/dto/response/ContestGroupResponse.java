// ContestGroupResponse.java
package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContestGroupResponse {
    private String masterQnCode;
    private String examName;
    private Integer examYear;
    private String questionText;
    private String currentKeyAnswer;
    private Integer setANo;
    private Integer setBNo;
    private Integer setCNo;
    private Integer setDNo;
    private Long totalContests;
    private Long totalExpertReviews;
    private List<ContestResponse> contests;
    private List<ExpertReviewDetailResponse> expertReviews;
}