import React, { useState, useRef, useEffect } from 'react';
import { useAtomValue } from 'jotai';
import { useNavigate, Navigate, useLocation } from 'react-router-dom';
import { Button } from 'primereact/button';
import { Toast } from 'primereact/toast';
import { Tag } from 'primereact/tag';

// --- STORE ---
import { selectedSetAtom, objectionCartAtom } from '@qpr/store/jotai/candidateAtoms';

// --- COMPONENTS ---
import { FullPageSpinner } from '@/common/components/FullPageSpinner';

// --- UTILS ---
import { getKeyAnswers } from '@qpr/utils/candidateApi';

// --- STYLES ---
import './QuestionList.scss';

const QuestionList = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const toast = useRef(null);

    // --- STATE ---
    const selectedSet = useAtomValue(selectedSetAtom);
    const cart = useAtomValue(objectionCartAtom);

    const [questions, setQuestions] = useState([]);
    const [loading, setLoading] = useState(false);

    // Get candidate profile + selected subject from localStorage
    const getCandidateProfile = () => {
        try {
            const profileStr = localStorage.getItem('candidateProfile');
            return profileStr ? JSON.parse(profileStr) : {};
        } catch (error) {
            console.error('Error parsing candidate profile:', error);
            return {};
        }
    };
    
    const candidateProfile = getCandidateProfile();
    const selectedSubjectFromStorage = (() => {
        try { return localStorage.getItem('selectedSubject') || null; }
        catch (error) { return null; }
    })();
    const selectedExamIdentifier = (() => {
        try { return localStorage.getItem('selectedExam') || null; }
        catch (error) { return null; }
    })();
    const selectedExamYear = (() => {
        try { return localStorage.getItem('selectedExamYear') || null; }
        catch (error) { return null; }
    })();

    // --- FETCH KEY ANSWERS FROM API ---
    useEffect(() => {
        if (!selectedSet) return;

        const fetchKeyAnswers = async () => {
            setLoading(true);
            try {
                // Pass subject chosen on dashboard (from localStorage) to the API
                const subject = selectedSubjectFromStorage || null;
                const response = await getKeyAnswers(selectedSet, subject, selectedExamIdentifier, selectedExamYear);

                // Map API response to component format
                // API returns: { qnNo, keyAnswer, masterQnCode, contestStatus, hasContest }
                // Component expects: { id, questionNumber, officialAnswer, masterQnCode, contestStatus, hasContest }
                const mappedQuestions = response.map((item) => ({
                    id: item.masterQnCode || `q-${item.qnNo}`,
                    questionNumber: item.qnNo,
                    officialAnswer: item.keyAnswer,
                    masterQnCode: item.masterQnCode,
                    contestStatus: item.contestStatus, // null or "DRAFT"
                    hasContest: item.hasContest, // true or false
                }));
                setQuestions(mappedQuestions);
            } catch (err) {
                // Handle error with toast notification
                const errorMessage = err.message || 'Failed to load answer key. Please try again.';
                toast.current?.show({
                    severity: 'error',
                    summary: 'Error',
                    detail: errorMessage,
                    life: 5000,
                });
                console.error('Error fetching key answers:', err);
            } finally {
                setLoading(false);
            }
        };

        fetchKeyAnswers();
    }, [selectedSet, location.state?.refresh]); // Refresh when coming from objection form

    const handleTileClick = (question) => {
        // Navigate to the new page, passing the question object in state
        navigate(`/candidate/objection/${question.id}`, { state: { question } });
    }

    if (!selectedSet) return <Navigate to="/candidate/dashboard" replace />;

    // Show loading spinner while fetching data
    if (loading && questions.length === 0) {
        return (
            <div className="dashboard-container">
                <Toast ref={toast} />
                <FullPageSpinner />
            </div>
        );
    }

    return (
        <div className="dashboard-container">
            <Toast ref={toast} />

            {/* --- SMART HEADER --- */}
            <div className="smart-header">
                {/* Left: Navigation & Title */}
                <div className="header-left">
                    <Button
                        icon="pi pi-arrow-left"
                        className="p-button-rounded p-button-text p-button-plain mr-2"
                        onClick={() => navigate('/candidate/dashboard')}
                        aria-label="Back"
                    />
                    <div className="flex flex-column">
                        <h2 className="m-0 text-lg md:text-xl font-bold text-900">Answer Key</h2>
                        <span className="hidden md:block text-xs text-500 mt-1">Select to represent</span>
                    </div>
                </div>

                {/* Right: Consolidated Info Bar (Exam, Subject, Series, Total) */}
                <div className="header-info-bar">
                    {/* Item 1: Exam */}
                    <div className="info-item">
                        <span className="label">Exam</span>
                        <span className="value">{selectedExamIdentifier || 'N/A'} - {selectedExamYear || 'N/A'}</span>
                    </div>

                    <div className="divider"></div>

                    {/* Item 2: Subject */}
                    <div className="info-item">
                        <span className="label">Subject</span>
                        <span className="value text-primary">{selectedSubjectFromStorage || candidateProfile.subject || 'N/A'}</span>
                    </div>

                    <div className="divider"></div>

                    {/* Item 3: Series */}
                    <div className="info-item">
                        <span className="label">Series</span>
                        <Tag value={selectedSet} severity="info" className="series-tag"></Tag>
                    </div>

                    <div className="divider"></div>

                    {/* Item 4: Total Count */}
                    <div className="info-item">
                        <span className="label">Total</span>
                        <span className="value">{questions.length}</span>
                    </div>
                </div>
            </div>

            {/* --- VERTICAL NEWSPAPER LAYOUT --- */}
            <div className="column-scroll-area">
                <div className="masonry-columns">
                    {questions.map((q) => {
                        const isContested = cart.some(item => item.questionId === q.id);
                        // If contestStatus is "DRAFT", use is-contested class
                        const hasDraftStatus = q.contestStatus === 'DRAFT';
                        const shouldShowContested = isContested || hasDraftStatus;
                        const answerKeyText = (q.officialAnswer ?? '').toString().trim();
                        const answerKeyDisplay = answerKeyText ? answerKeyText : '-';
                        
                        return (
                            <div
                                key={q.id}
                                className={`matrix-card ${shouldShowContested ? 'is-contested' : ''}`}
                                onClick={() => handleTileClick(q)}
                            >
                                {/* Left: Q Number */}
                                <div className="q-side">
                                    <span className="num">{q.questionNumber}</span>
                                </div>

                                {/* Right: Answer Key (Border handles the divider) */}
                                <div className="a-side">
                                    <span className="key-char">{answerKeyDisplay}</span>
                                </div>
                            </div>
                        );
                    })}
                </div>
            </div>

            {/* --- MOBILE FAB --- */}
            {(() => {
                // Count total number of drafts from API response (questions with contestStatus === "DRAFT")
                const draftCount = questions.filter(q => q.contestStatus === 'DRAFT').length;
                
                if (draftCount > 0) {
                    return (
                        <div
                            className="mobile-cart-fab"
                            onClick={() => navigate('/candidate/review')}
                        >
                            <i className="pi pi-file-edit mr-2"></i>
                            <span>Review Representations</span>
                            <span className="count-badge">{draftCount}</span>
                        </div>
                    );
                }
                return null;
            })()}
        </div>
    );
};

export default QuestionList;