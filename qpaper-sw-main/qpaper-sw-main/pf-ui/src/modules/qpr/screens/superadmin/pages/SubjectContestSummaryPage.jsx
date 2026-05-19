import { useState, useEffect, useMemo, useCallback } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useQuery, keepPreviousData } from '@tanstack/react-query';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { InputText } from 'primereact/inputtext';
import { Button } from 'primereact/button';
import { ProgressSpinner } from 'primereact/progressspinner';
import { Dialog } from 'primereact/dialog';
import { Chart } from 'primereact/chart';
import {
    getContestSummary,
    getSAGroupedContests,
    getSAGroupedContestsByReason,
    getSAContestGroupDetails,
    getSAReasonGroupDetails,
} from '@qpr/utils/superAdminApi';
import { getApproverContestsDetails } from '@qpr/utils/approverApi';
import CompactContestList from '@qpr/components/ContestTable/CompactContestList';
import AnalysisWidget from '@qpr/components/ContestAnalysisWidget/AnalysisWidget';
import '../styles/SubjectContestSummary.scss';

// Super admin analysis configs (use super-admin endpoints, no assignment check)
const SA_ANALYSIS_CONFIG = {
    CLAIM: {
        type: 'CLAIM',
        summaryApi: getSAGroupedContests,
        detailApi: (masterQnCode, groupId, option, page, size) =>
            getSAContestGroupDetails(masterQnCode, groupId, option, page, size),
        labels: { headerPrefix: 'Claimed', footerMore: 'references', viewAction: 'References' },
        mapSummary: (data) => (data || []).map((g) => ({
            displayName: g.displayName,
            contestCount: g.contestCount,
            groupId: g.groupId,
        })),
    },
    REASON: {
        type: 'REASON',
        summaryApi: getSAGroupedContestsByReason,
        detailApi: (masterQnCode, groupId, option, page, size) =>
            getSAReasonGroupDetails(masterQnCode, groupId, option, page, size),
        labels: { headerPrefix: 'Reasons for', footerMore: 'reasons', viewAction: 'Reasons' },
        mapSummary: (data) => (data || []).map((g) => ({
            displayName: g.reasonText || g.displayName,
            contestCount: g.count || g.contestCount,
            groupId: g.reasonId || g.groupId || g.reasonText,
        })),
    },
};

const RANK_COLORS = ['#16a34a', '#2196F3', '#FF9800', '#F44336', '#9E9E9E'];
const OPTION_LABELS = ['A', 'B', 'C', 'D', 'N'];
const OPTION_DISPLAY = { A: 'Option A', B: 'Option B', C: 'Option C', D: 'Option D', N: 'None' };

// Returns a color map { A: color, B: color, ... } based on count ranking
const getRankedColors = (countsObj) => {
    const sorted = [...OPTION_LABELS].sort((a, b) => (countsObj[b] || 0) - (countsObj[a] || 0));
    const colorMap = {};
    let rank = 0;
    for (let i = 0; i < sorted.length; i++) {
        // Same count as previous gets same rank/color
        if (i > 0 && (countsObj[sorted[i]] || 0) === (countsObj[sorted[i - 1]] || 0)) {
            colorMap[sorted[i]] = colorMap[sorted[i - 1]];
        } else {
            rank = i;
            colorMap[sorted[i]] = RANK_COLORS[rank];
        }
    }
    return colorMap;
};

// --- Stat Card ---
const StatCard = ({ label, value, icon, accent }) => (
    <div className="stat-card" style={{ borderTopColor: accent }}>
        <div className="stat-card__icon" style={{ color: accent, background: `${accent}14` }}>
            <i className={icon} />
        </div>
        <div className="stat-card__body">
            <span className="stat-card__value">{value}</span>
            <span className="stat-card__label">{label}</span>
        </div>
    </div>
);

// --- Inline Option Bar (for the table row) ---
const OptionBar = ({ count, max, color, label, isKey }) => {
    const pct = max > 0 ? (count / max) * 100 : 0;
    return (
        <div className="opt-bar-row">
            <div className="opt-bar-track">
                <div
                    className="opt-bar-fill"
                    style={{ width: `${Math.max(pct, 2)}%`, background: color }}
                />
            </div>
            <span className={`opt-bar-label${isKey ? ' opt-bar-label--key' : ''}`}>{label}({count})</span>
        </div>
    );
};

const OptionDistributionCell = ({ row }) => {
    const max = Math.max(row.optionA, row.optionB, row.optionC, row.optionD, row.optionN, 1);
    const counts = { A: row.optionA, B: row.optionB, C: row.optionC, D: row.optionD, N: row.optionN };
    const colors = getRankedColors(counts);
    return (
        <div className="opt-dist-cell">
            {OPTION_LABELS.map((opt) => (
                <OptionBar
                    key={opt}
                    label={opt}
                    count={counts[opt]}
                    max={max}
                    color={colors[opt]}
                    isKey={row.keyAnswer?.toUpperCase() === opt}
                />
            ))}
        </div>
    );
};

// --- Detail Dialog Content (chart + breakdown) ---
const QuestionDetailContent = ({ question }) => {
    if (!question) return null;

    const counts = [question.optionA, question.optionB, question.optionC, question.optionD, question.optionN];
    const countsObj = { A: question.optionA, B: question.optionB, C: question.optionC, D: question.optionD, N: question.optionN };
    const total = counts.reduce((a, b) => a + b, 0) || 1;
    const colors = getRankedColors(countsObj);

    const barData = {
        labels: OPTION_LABELS.map((l) => OPTION_DISPLAY[l]),
        datasets: [
            {
                data: counts,
                backgroundColor: OPTION_LABELS.map((l) => colors[l]),
                borderRadius: 4,
                barThickness: 22,
            },
        ],
    };

    const barOptions = {
        indexAxis: 'y',
        responsive: true,
        maintainAspectRatio: true,
        aspectRatio: 2.5,
        plugins: {
            legend: { display: false },
            datalabels: {
                anchor: 'end',
                align: 'end',
                color: '#334155',
                font: { weight: 600, size: 12 },
                formatter: (val) => (val > 0 ? val : ''),
            },
        },
        scales: {
            x: {
                beginAtZero: true,
                grid: { display: false },
                ticks: { stepSize: 1, font: { size: 11 } },
            },
            y: {
                grid: { display: false },
                ticks: { autoSkip: false, font: { size: 12, weight: 600 } },
            },
        },
    };

    return (
        <div className="detail-dialog__content">
            <div className="detail-dialog__bar-chart">
                <Chart type="bar" data={barData} options={barOptions} />
            </div>

            {/* Breakdown list */}
            <div className="detail-dialog__breakdown">
                {OPTION_LABELS.map((opt) => {
                    const count = counts[OPTION_LABELS.indexOf(opt)];
                    const pct = ((count / total) * 100).toFixed(1);
                    const isKey = question.keyAnswer?.toUpperCase() === opt;
                    return (
                        <div
                            key={opt}
                            className={`breakdown-row${isKey ? ' breakdown-row--key' : ''}`}
                        >
                            <span
                                className="breakdown-dot"
                                style={{ background: colors[opt] }}
                            />
                            <span className="breakdown-label">{OPTION_DISPLAY[opt]}</span>
                            <span className="breakdown-count">{count}</span>
                            <span className="breakdown-pct">({pct}%)</span>
                        </div>
                    );
                })}
                <div className="breakdown-total">
                    Total Representations: <strong>{total}</strong>
                </div>
            </div>
        </div>
    );
};

// --- Contest Detail Dialog (All Contests + Grouped tabs) ---
const ContestDetailDialog = ({ visible, onHide, masterQnCode, questionNo, totalContests: totalContestsProp }) => {
    const [activeTab, setActiveTab] = useState('all_contests');
    const [pagination, setPagination] = useState({ page: 0, size: 10 });

    const { data: contestData, isFetching } = useQuery({
        queryKey: ['superAdminContests', masterQnCode, pagination.page, pagination.size],
        queryFn: () => getApproverContestsDetails(masterQnCode, pagination.page, pagination.size),
        enabled: !!masterQnCode && visible,
        placeholderData: keepPreviousData,
    });

    const contests = useMemo(() => {
        return (contestData?.contests || []).map((item) => ({
            contestID: item.id?.toString(),
            candidateId: item.candidateName || item.id?.toString(),
            claimedAnswer: item.candidateOption,
            remark: item.reason || '',
            files: item.files || [],
            groupId: item.userGroupId || item.groupId,
        }));
    }, [contestData]);

    const totalRecords = contestData?.totalContests || totalContestsProp || 0;

    // Reset tab & pagination when dialog opens with a new question
    useEffect(() => {
        if (visible) {
            setActiveTab('all_contests');
            setPagination({ page: 0, size: 10 });
        }
    }, [visible, masterQnCode]);

    const tabs = [
        { id: 'all_contests', label: 'All Representations', icon: 'pi pi-list', badge: totalRecords },
        { id: 'grouped_reference', label: 'Grouped by Reference', icon: 'pi pi-book' },
        { id: 'grouped_reason', label: 'Grouped by Reason', icon: 'pi pi-comments' },
    ];

    return (
        <Dialog
            visible={visible}
            onHide={onHide}
            header={
                <span className="contest-dialog-title">
                    Q.{questionNo} (Series A) — Representation Details
                </span>
            }
            className="contest-workspace-dialog"
            modal
            dismissableMask
            draggable={false}
            resizable={false}
            style={{ width: '85vw', maxWidth: '1100px' }}
        >
            <div className="contest-workspace-tabs">
                {tabs.map((tab) => (
                    <button
                        key={tab.id}
                        className={`workspace-tab-item ${activeTab === tab.id ? 'active' : ''}`}
                        onClick={() => setActiveTab(tab.id)}
                    >
                        {tab.icon && <i className={`${tab.icon} mr-2`} />}
                        {tab.label}
                        {tab.badge !== undefined && (
                            <span className="workspace-tab-badge">{tab.badge}</span>
                        )}
                    </button>
                ))}
            </div>
            <div className="contest-workspace-content">
                {activeTab === 'all_contests' && (
                    totalRecords > 0 ? (
                        <CompactContestList
                            data={contests}
                            loading={isFetching}
                            totalRecords={totalRecords}
                            onPageChange={(page, size) => setPagination({ page, size })}
                        />
                    ) : (
                        <div className="contest-workspace-empty">
                            No representations recorded yet.
                        </div>
                    )
                )}
                {activeTab === 'grouped_reference' && (
                    <AnalysisWidget config={SA_ANALYSIS_CONFIG.CLAIM} masterQnCode={masterQnCode} />
                )}
                {activeTab === 'grouped_reason' && (
                    <AnalysisWidget config={SA_ANALYSIS_CONFIG.REASON} masterQnCode={masterQnCode} />
                )}
            </div>
        </Dialog>
    );
};

// =============================================================================
// Main Page Component
// =============================================================================
const SubjectContestSummaryPage = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const { examIdentifier, subjectName, examName } = location.state || {};

    const [data, setData] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState(null);
    const [search, setSearch] = useState('');
    const [first, setFirst] = useState(0);
    const [rows, setRows] = useState(150);
    const [selectedQuestion, setSelectedQuestion] = useState(null);
    const [dialogVisible, setDialogVisible] = useState(false);
    const [contestDialogQuestion, setContestDialogQuestion] = useState(null);

    useEffect(() => {
        if (!examIdentifier || !subjectName) {
            setError('Missing exam or subject information.');
            setLoading(false);
            return;
        }
        let cancelled = false;
        setLoading(true);
        getContestSummary(examIdentifier, subjectName)
            .then((res) => {
                if (!cancelled) {
                    setData(res);
                }
            })
            .catch((err) => {
                if (!cancelled) setError(err.message || 'Failed to load contest summary.');
            })
            .finally(() => {
                if (!cancelled) setLoading(false);
            });
        return () => { cancelled = true; };
    }, [examIdentifier, subjectName]);

    const filteredQuestions = useMemo(() => {
        if (!data?.questions) return [];
        if (!search.trim()) return data.questions;
        const q = search.trim();
        return data.questions.filter((r) => String(r.questionNo).includes(q));
    }, [data, search]);

    const handleRowClick = useCallback((e) => {
        setSelectedQuestion(e.data);
        setDialogVisible(true);
    }, []);

    const handleBack = useCallback(() => {
        if (location.pathname.startsWith('/viewer')) {
            navigate('/viewer/representation-status');
        } else if (location.pathname.startsWith('/admin')) {
            navigate('/admin/representation-status');
        } else {
            navigate('/super-admin', { state: { tab: 'contest-details' } });
        }
    }, [navigate, location.pathname]);

    const contestRate = data
        ? data.totalQuestions > 0
            ? ((data.questionsContested / data.totalQuestions) * 100).toFixed(1)
            : '0.0'
        : '0.0';

    // --- Column templates ---
    const questionNoBody = useCallback((row) => (
        <span className="qno-cell">Q.{row.questionNo}</span>
    ), []);

    const keyAnswerBody = useCallback((row) => (
        row.keyAnswer
            ? <span className="key-answer-badge">{row.keyAnswer.toUpperCase()}</span>
            : <span className="key-answer-na">—</span>
    ), []);

    const optionDistBody = useCallback((row) => <OptionDistributionCell row={row} />, []);

    const viewContestsBody = useCallback((row) => (
        <Button
            icon="pi pi-eye"
            label="View"
            className="p-button-sm p-button-outlined btn-view-contests"
            onClick={(e) => {
                e.stopPropagation();
                setContestDialogQuestion(row);
            }}
        />
    ), []);

    // --- Render ---
    if (loading) {
        return (
            <div className="contest-summary-page contest-summary-page--loading">
                <ProgressSpinner style={{ width: '50px', height: '50px' }} />
                <p>Loading representation summary...</p>
            </div>
        );
    }

    if (error || !data) {
        return (
            <div className="contest-summary-page contest-summary-page--error">
                <i className="pi pi-exclamation-triangle" style={{ fontSize: '2rem', color: '#ef4444' }} />
                <p>{error || 'No data available.'}</p>
                <Button label="Back" icon="pi pi-arrow-left" className="p-button-text" onClick={handleBack} />
            </div>
        );
    }

    return (
        <div className="contest-summary-page">
            {/* Header */}
            <div className="summary-header">
                <div className="summary-header__info">
                    <h1 className="summary-header__title">
                        {data.examName} — {data.subject}
                    </h1>
                    <span className="summary-header__sub">
                        Exam Identifier: {data.examIdentifier}
                    </span>
                </div>
                <Button
                    icon="pi pi-arrow-left"
                    label="Back"
                    className="p-button-text summary-back-btn"
                    onClick={handleBack}
                />
            </div>

            {/* Stat Cards */}
            <div className="summary-stats">
                <StatCard
                    label="Total Questions"
                    value={data.totalQuestions}
                    icon="pi pi-list"
                    accent="#07739C"
                />
                <StatCard
                    label="Questions Represented"
                    value={data.questionsContested}
                    icon="pi pi-flag"
                    accent="#2196F3"
                />
                <StatCard
                    label="Total Representations"
                    value={data.totalContests}
                    icon="pi pi-users"
                    accent="#FF9800"
                />
                <StatCard
                    label="Representation %"
                    value={`${contestRate}%`}
                    icon="pi pi-percentage"
                    accent="#4CAF50"
                />
            </div>

            {/* Questions Table */}
            <div className="summary-table-card">
                <div className="summary-table-card__header">
                    <h2>Questions Represented</h2>
                    <div className="search-wrap">
                        <i className="pi pi-search search-icon" aria-hidden />
                        <InputText
                            value={search}
                            onChange={(e) => { setSearch(e.target.value); setFirst(0); }}
                            placeholder="Search by question number"
                            className="search-input"
                        />
                    </div>
                </div>
                <div className="summary-table-card__body">
                    <DataTable
                        value={filteredQuestions}
                        dataKey="questionNo"
                        className="summary-datatable"
                        paginator
                        rows={rows}
                        first={first}
                        onPage={(e) => { setFirst(e.first); setRows(e.rows); }}
                        rowsPerPageOptions={[10, 25, 50, 100, 150]}
                        paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
                        emptyMessage="No contested questions found."
                        onRowClick={handleRowClick}
                        scrollable
                        scrollHeight="flex"
                        sortMode="single"
                        removableSort
                    >
                        <Column
                            field="questionNo"
                            header="Q.No (Set A)"
                            sortable
                            body={questionNoBody}
                            style={{ width: '12%' }}
                            className="col-qno"
                        />
                        <Column
                            field="totalContests"
                            header="Total Representations"
                            sortable
                            style={{ width: '14%' }}
                        />
                        <Column
                            field="keyAnswer"
                            header="Provisional Answer Key"
                            sortable
                            body={keyAnswerBody}
                            style={{ width: '12%' }}
                            className="col-key"
                        />
                        <Column
                            header="Option Distribution"
                            body={optionDistBody}
                            style={{ width: '50%' }}
                        />
                        <Column
                            header="More Details"
                            body={viewContestsBody}
                            style={{ width: '8%' }}
                            className="col-view-contests"
                        />
                    </DataTable>
                </div>
            </div>

            {/* Contest Workspace Dialog */}
            <ContestDetailDialog
                visible={!!contestDialogQuestion}
                onHide={() => setContestDialogQuestion(null)}
                masterQnCode={contestDialogQuestion?.masterQnCode}
                questionNo={contestDialogQuestion?.questionNo}
                totalContests={contestDialogQuestion?.totalContests}
            />

            {/* Detail Dialog */}
            <Dialog
                visible={dialogVisible}
                onHide={() => setDialogVisible(false)}
                header={
                    <div className="detail-dialog__header">
                        <span className="detail-dialog__title">
                            Q.{selectedQuestion?.questionNo} (Series A) — Option Distribution
                        </span>
                        {selectedQuestion?.keyAnswer && (
                            <span className="detail-dialog__key-badge">
                                Key Answer: <strong>{selectedQuestion.keyAnswer.toUpperCase()}</strong>
                            </span>
                        )}
                    </div>
                }
                className="contest-detail-dialog"
                modal
                dismissableMask
                draggable={false}
                resizable={false}
                style={{ width: '720px' }}
            >
                <QuestionDetailContent question={selectedQuestion} />
            </Dialog>
        </div>
    );
};

export default SubjectContestSummaryPage;
