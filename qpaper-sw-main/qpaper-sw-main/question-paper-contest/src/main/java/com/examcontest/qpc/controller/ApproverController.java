package com.examcontest.qpc.controller;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.examcontest.qpc.dto.request.GetContestDetailsRequest;
import com.examcontest.qpc.dto.request.GetExpertQuestionsRequest;
import com.examcontest.qpc.dto.request.ResolveRequest;
import com.examcontest.qpc.dto.response.ApproverQuestionResponse;
import com.examcontest.qpc.dto.response.ContestDetailResponse;
import com.examcontest.qpc.dto.response.ContestGroupResponse;
import com.examcontest.qpc.exception.CustomException;
import com.examcontest.qpc.service.ApproverService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/approver")
@RequiredArgsConstructor
@Slf4j
public class ApproverController {

    private final ApproverService approverService;

    @PostMapping("/questions/list-all")
    public ResponseEntity<List<ApproverQuestionResponse>> getAllQuestions(@Valid @RequestBody RequestInfo request) {
        try {
            List<ApproverQuestionResponse> questions = approverService.getAllQuestionsWithResolutionStatus();
            return ResponseEntity.ok(questions);
        }
        catch (CustomException e) {
            log.error("Error while fetching all questions list: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }


    @PostMapping("/questions/list")
    public ResponseEntity<List<ApproverQuestionResponse>> getApproverQuestions(
            @Valid @RequestBody GetExpertQuestionsRequest request) {   // rename if needed

        try {
            String approverUuid = String.valueOf(request.getRequestInfo()
                    .getUserInfo()
                    .getUserDetails()
                    .getUuid());

            List<ApproverQuestionResponse> questions =
                    approverService.getAssignedQuestionsForApprover(approverUuid);

            return ResponseEntity.ok(questions);
        }catch (CustomException e) {
            log.error("Error while fetching questions list: {}", e.getMessage());
            throw e;
        }catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/list")
    public ResponseEntity<List<ContestGroupResponse>> getAllContests(@Valid @RequestBody RequestInfo request) {
        try {
            List<ContestGroupResponse> contests = approverService.getAllContests();
            return ResponseEntity.ok(contests);
        }
        catch (CustomException e) {
            log.error("Error while fetching contests list: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    @PostMapping("/contests/resolve")
    public ResponseEntity<String> resolveContest(@Valid @RequestBody ResolveRequest request) {
        try {
            String approverUuid = String.valueOf(request.getRequestInfo()
                    .getUserInfo()
                    .getUserDetails()
                    .getUuid());
            String result = approverService.resolveContest(approverUuid, request);
            return ResponseEntity.ok(result);
        }
        catch (CustomException e) {
            log.error("Error while resolving contest: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }

    /**
     * Update attachment (fileStoreId/fileName) on a resolution immediately,
     * without requiring a full decision submit.
     */
    @PostMapping("/updateAttachment")
    public ResponseEntity<String> updateAttachment(@RequestBody ResolveRequest request) {
        try {
            String approverUuid = String.valueOf(request.getRequestInfo()
                    .getUserInfo()
                    .getUserDetails()
                    .getUuid());
            String result = approverService.updateAttachment(
                    approverUuid,
                    request.getMasterQnCode(),
                    request.getFileStoreId(),
                    request.getFileName());
            return ResponseEntity.ok(result);
        } catch (CustomException e) {
            throw e;
        } catch (Exception e) {
            log.error("Update attachment failed: {}", e.getMessage(), e);
            throw new CustomException("UPDATE_FAILED", "Failed to update attachment. Please try again.");
        }
    }

    @PostMapping("/contests/details")
    public ResponseEntity<ContestDetailResponse> getContestDetails(
            @Valid @RequestBody GetContestDetailsRequest request) {
        try {
            ContestDetailResponse details = approverService.getContestDetails(request.getMasterQnCode(), request);
            return ResponseEntity.ok(details);
        }
        catch (CustomException e) {
            log.error("Error while fetching contest details: {}", e.getMessage());
            throw e;
        } catch (Throwable e) {
            throw e;
        }
    }
}