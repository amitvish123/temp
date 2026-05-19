import { useEffect } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { fetchApproverDashboardList } from '../services/approverService';
import { useAuthState } from '@/common/store/jotai/auth';

export const useApproverDashboard = (toastRef) => {
    const navigate = useNavigate();
    const { user } = useAuthState();
    

    const { 
        data: questions = [], 
        isLoading, 
        isError, 
        error 
    } = useQuery({
        queryKey: ['approverDashboardList'],
        queryFn: fetchApproverDashboardList,
        staleTime: 0,
        retry: 1,
        enabled: !!user?.username
    });

    // Handle v5 error side-effects
    useEffect(() => {
        if (isError && error) {
            console.error('Error fetching approver list:', error);
            toastRef.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: 'Failed to load data.'
            });
        }
    }, [isError, error, toastRef]);

    const handleActionClick = (rowData) => {
        navigate(`/approver/review/${rowData.masterQnCode}`);
    };

    return {
        questions,
        isLoading,
        isError,
        handleActionClick,
        totalAssigned: questions.length,
        totalApproved: questions.filter(q => q.isResolved).length,
        totalPending: questions.filter(q => !q.isResolved).length
    };
};