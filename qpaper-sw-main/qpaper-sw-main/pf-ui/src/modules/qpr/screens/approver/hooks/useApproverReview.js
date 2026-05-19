import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient, keepPreviousData } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import {
    fetchApproverQuestionDetails,
    fetchApproverPaginatedContests,
    submitApproverAction
} from '../services/approverService';
import { useResizableLayout } from '@/common/hooks/useResizableLayout';

const INVALID_CHARS_MESSAGE = 'Remarks contain invalid or unsafe characters. Allowed: English letters (A-Z, a-z), Hindi/Devanagari, digits (0-9), Greek letters (α β γ Σ Π Ω), math/science symbols (± × ÷ √ ∑ ∫ ∞ ≠ ≤ ≥ ∈ ∉ ∝ ∂), arrows (→ ← ↑ ↓ ⇌ ⇒), superscripts/subscripts, and punctuation (. , ; : \' " ( ) [ ] { } - _ / ? ! @ # $ % ^ & * + = | ~ ` < >).';

export const useApproverReview = (questionId, toastRef) => {
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    //  Pagination State ---
    const [pagination, setPagination] = useState({ page: 0, size: 10 });

    // --- 1. Query Master Data & Expert Verdicts ---
    const { 
        data: taskDetails, 
        isLoading: isTaskLoading, 
        isError,
        error
    } = useQuery({
        queryKey: ['approverQuestionDetails', questionId],
        queryFn: () => fetchApproverQuestionDetails(questionId),
        enabled: !!questionId,
        staleTime: 5 * 60 * 1000,
        retry: 1,
        // onError removed for v5 compatibility
    });

    // Handle v5 error side-effects for task details
    useEffect(() => {
        if (isError && error) {
            console.error('Error:', error);
            toastRef.current?.show({ severity: 'error', summary: 'Error', detail: 'Failed to load data.' });
        }
    }, [isError, error, toastRef]);

    // --- 2.  Query Paginated Contests ---
    const {
        data: contestData,
        isLoading: isContestsLoading,
        isFetching: isContestsFetching
    } = useQuery({
        queryKey: ['approverContests', questionId, pagination.page, pagination.size],
        queryFn: () => fetchApproverPaginatedContests(questionId, pagination.page, pagination.size),
        enabled: !!questionId,
        placeholderData: keepPreviousData, // Official v5 approach
    });

    // --- 3. Mutation ---
    const mutation = useMutation({
        mutationFn: submitApproverAction,
        onSuccess: () => {
            toastRef.current?.show({ severity: 'success', summary: 'Processed', detail: 'Decision submitted.' });
            
            // Invalidate local detail queries silently
            queryClient.invalidateQueries({
                queryKey: ['approverQuestionDetails', questionId],
                refetchType: 'none'
            });
            queryClient.invalidateQueries({
                queryKey: ['approverContests', questionId],
                refetchType: 'none'
            });

            // Invalidate the Dashboard List so it updates upon navigation
            queryClient.invalidateQueries({
                queryKey: ['approverDashboardList']
            });

            setTimeout(() => navigate('/approver/dashboard'), 1000);
        },
        onError: (err) => {
            const detail = err.message === 'INVALID_REVIEW_TEXT_CHARS' ? INVALID_CHARS_MESSAGE : err.message;
            toastRef.current?.show({ severity: 'error', summary: 'Submission Failed', detail });
        }
    });

    const handleSubmit = (formData) => {
        if (!taskDetails) return;

        const recommendedOption =
            formData.decision === 'NO_CHANGE'
                ? (taskDetails.officialAnswer || null)
                : formData.decision === 'DROP'
                    ? 'DROP'
                    : (formData.newKey || null);

        mutation.mutate({
            ...formData,
            recommendedOption,
            masterQnCode: taskDetails.masterQnCode
        });
    };

    // --- 4. UI Logic (Complex Resizing) ---
    const layout = useResizableLayout({
        initialLeftWidth: 70,
        initialTopHeight: 50,
        minWidth: 30, 
        maxWidth: 80
    });

    // --- Merge Data for the Component ---
    const task = taskDetails ? {
        ...taskDetails,
        contests: contestData?.items || []
    } : null;

    return {
        task,
        
        // Total loading state (true on initial load)
        isLoading: isTaskLoading || (isContestsLoading && !contestData),
        isError,
        isSubmitting: mutation.isPending,
        handleSubmit,
        layout,
        
        //  Expose pagination controls ---
        totalContests: contestData?.totalRecords || 0,
        isContestsLoading: isContestsFetching, 
        fetchContestsPage: (page, size) => setPagination({ page, size })
    };
};