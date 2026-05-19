import { useEffect, useMemo, useState } from 'react';

import ContestDetailsPage from '@/modules/qpr/screens/superadmin/pages/ContestDetailsPage';
import {
    mapApiExamsToTable,
    mapApiSubjectsToTable,
} from '@/modules/qpr/screens/superadmin/utils/superAdminDataMapper';
import { getSuperAdminExams } from '@/modules/qpr/utils/superAdminApi';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';

import '@/modules/qpr/screens/superadmin/styles/SuperAdminConsole.scss';

const ViewerRepresentationStatusPage = () => {
    const [apiExams, setApiExams] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        let cancelled = false;
        const load = async () => {
            try {
                const response = await getSuperAdminExams();
                if (cancelled) return;
                setApiExams(Array.isArray(response) ? response : []);
            } catch (err) {
                if (cancelled) return;
                setError(err.message || 'Failed to load exams. Please try again.');
                setApiExams([]);
            } finally {
                if (!cancelled) setLoading(false);
            }
        };
        load();
        return () => { cancelled = true; };
    }, []);

    const exams = useMemo(() => mapApiExamsToTable(apiExams), [apiExams]);
    const subjects = useMemo(() => mapApiSubjectsToTable(apiExams), [apiExams]);

    if (loading) return <FullPageSpinner />;

    return (
        <div className="super-admin-console-wrapper">
            <div className="super-admin-console">
                <header className="dashboard-header">
                    <h1 className="console-page-title">Representation Status</h1>
                </header>
                <div className="console-body">
                    {error && <div className="error-text" style={{ padding: '0 1rem' }}>{error}</div>}
                    <div className="console-tab-content contest-details-tab">
                        <ContestDetailsPage exams={exams} subjects={subjects} />
                    </div>
                </div>
            </div>
        </div>
    );
};

export default ViewerRepresentationStatusPage;
