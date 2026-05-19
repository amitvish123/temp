import { useState, useEffect } from 'react';
import { useQuery, useMutation, useQueryClient, keepPreviousData } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { fetchExpertQuestionDetails, fetchPaginatedContests, submitExpertDecision } from '../services/expertService';
import { useResizableLayout } from '@/common/hooks/useResizableLayout';

const INVALID_CHARS_MESSAGE = 'Remarks contain invalid or unsafe characters. Allowed: English letters (A-Z, a-z), Hindi/Devanagari, digits (0-9), Greek letters (α β γ Σ Π Ω), math/science symbols (± × ÷ √ ∑ ∫ ∞ ≠ ≤ ≥ ∈ ∉ ∝ ∂), arrows (→ ← ↑ ↓ ⇌ ⇒), superscripts/subscripts, and punctuation (. , ; : \' " ( ) [ ] { } - _ / ? ! @ # $ % ^ & * + = | ~ ` < >).';

export const useExpertReview = (questionId, toastRef) => {
    const navigate = useNavigate();
    const queryClient = useQueryClient();

    const [pagination, setPagination] = useState({ page: 0, size: 10 });

    // --- 1. Query Question Master Data ---
    const {
        data: questionDetails,
        isLoading: isQuestionLoading,
        isError,
        error
    } = useQuery({
        queryKey: ['expertQuestionDetails', questionId],
        queryFn: () => fetchExpertQuestionDetails(questionId),
        enabled: !!questionId,
        staleTime: 5 * 60 * 1000,
        // onError is removed in v5. Handled in useEffect below.
    });

    // Handle the query error side-effect for v5
    useEffect(() => {
        if (isError && error) {
            console.error('Fetch error:', error);
            toastRef.current?.show({ severity: 'error', summary: 'Error', detail: error.message });
            const timer = setTimeout(() => navigate('/expert/dashboard'), 2000);
            return () => clearTimeout(timer);
        }
    }, [isError, error, navigate, toastRef]);

    // --- 2. Query Paginated Contests ---
    const {
        data: contestData,
        isLoading: isContestsLoading,
        isFetching: isContestsFetching
    } = useQuery({
        queryKey: ['expertContests', questionId, pagination.page, pagination.size],
        queryFn: () => fetchPaginatedContests(questionId, pagination.page, pagination.size),
        enabled: !!questionId,
        placeholderData: keepPreviousData, // Official v5 approach
    });

    // --- 3. Mutation (Write) ---
    const mutation = useMutation({
        mutationFn: submitExpertDecision,
        onSuccess: () => {
            toastRef.current?.show({ severity: 'success', summary: 'Success', detail: 'Opinion submitted successfully' });
            
            // 1. Invalidate the specific details (silently, no refetch while unmounting)
            queryClient.invalidateQueries({ 
                queryKey: ['expertQuestionDetails', questionId],
                refetchType: 'none' 
            });
            queryClient.invalidateQueries({ 
                queryKey: ['expertContests', questionId],
                refetchType: 'none' 
            }); 

            // 2. Invalidate the Dashboard List so it's fresh when we land there
            queryClient.invalidateQueries({ 
                queryKey: ['expertDashboardList'] 
            });

            setTimeout(() => navigate('/expert/dashboard'), 1000);
        },
        onError: (err) => {
            console.error('Submission error:', err);
            const detail = err.message === 'INVALID_REVIEW_TEXT_CHARS' ? INVALID_CHARS_MESSAGE : err.message;
            toastRef.current?.show({ severity: 'error', summary: 'Submission Failed', detail });
        }
    });

    const handleSubmit = (formData) => {
        if (!questionDetails) return;

        const recommendedOption =
            formData.decision === 'NO_CHANGE'
                ? (questionDetails.officialAnswer || null)
                : formData.decision === 'DROP'
                    ? 'DROP'
                    : (formData.newKey || null);

        mutation.mutate({
            ...formData,
            recommendedOption,
            masterQnCode: questionDetails.masterQnCode
        });
    };

    // --- 4. UI Logic (Resizing) ---
    const layout = useResizableLayout({
        initialLeftWidth: 70
    });

    const question = questionDetails ? {
        ...questionDetails,
        contests: contestData?.items || []
    } : null;

    return {
        question,
        isLoading: isQuestionLoading || (isContestsLoading && !contestData),
        isError,
        isSubmitting: mutation.isPending,
        handleSubmit,
        layout,
        totalContests: contestData?.totalRecords,
        isContestsLoading: isContestsFetching,
        fetchContestsPage: (page, size) => setPagination({ page, size })
    };
};