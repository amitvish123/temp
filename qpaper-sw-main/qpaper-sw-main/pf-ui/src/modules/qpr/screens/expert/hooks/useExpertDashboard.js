import { useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { fetchExpertDashboardList } from '../services/expertService';
import { useAuthState } from '@/common/store/jotai/auth';

export const useExpertDashboard = (toastRef) => {
    const navigate = useNavigate();
    const { user } = useAuthState();

    const { 
        data: questions = [], 
        isLoading, 
        isError, 
        error 
    } = useQuery({
        queryKey: ['expertDashboardList'],
        queryFn: fetchExpertDashboardList,
        staleTime: 0,
        retry: 1,
        enabled: !!user?.username

    });

    // Handle v5 error side-effects
    useEffect(() => {
        if (isError && error) {
            console.error('Error fetching questions:', error);
            toastRef.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: error.message || 'Failed to load data'
            });
        }
    }, [isError, error, toastRef]);

    const handleReviewClick = (rowData) => {
        navigate(`/expert/review/${rowData.masterQnCode}`);
    };

    return {
        questions,
        isLoading,
        isError,
        handleReviewClick,
        totalAssigned: questions.length,
        totalReviewed: questions.filter(q => q.isReviewed).length,
        totalPending: questions.filter(q => !q.isReviewed).length
    };
};