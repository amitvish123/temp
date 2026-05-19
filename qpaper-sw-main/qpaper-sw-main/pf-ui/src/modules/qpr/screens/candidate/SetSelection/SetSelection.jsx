import React, { useState, useEffect, useRef } from 'react';
import { useSetAtom } from 'jotai';
import { useNavigate } from 'react-router-dom';
import { Ripple } from 'primereact/ripple';
import { Dropdown } from 'primereact/dropdown';
import { Toast } from 'primereact/toast';
import { Card } from 'primereact/card';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';
import ConfirmDialog from '@/common/components/ConfirmDialog';

// Store & API
import { selectedSetAtom } from '@/modules/qpr/store/jotai/candidateAtoms';
import { getCandidateProfile, getAckDetails, getKeyAnswers } from '@/modules/qpr/utils/candidateApi';

// Styles
import './SetSelection.scss';

const getInitials = (name) => {
    if (!name || typeof name !== 'string') return '';
    const parts = name.trim().split(/\s+/);
    if (parts.length === 1) return parts[0].charAt(0).toUpperCase();
    return `${parts[0].charAt(0)}${parts[parts.length - 1].charAt(0)}`.toUpperCase();
};

const SetSelection = () => {
    const setSelectedSet = useSetAtom(selectedSetAtom);
    const navigate = useNavigate();
    const toastRef = useRef(null);

    // --- State (Now forced to empty on load) ---
    const [candidateProfile, setCandidateProfile] = useState(null);
    const [isLoadingProfile, setIsLoadingProfile] = useState(true);

    const [selectedExam, setSelectedExam] = useState(null);
    const [selectedSubject, setSelectedSubject] = useState(null);
    const [localSelectedSet, setLocalSelectedSet] = useState('');
    const [isCheckingSet, setIsCheckingSet] = useState(false);
    const [contestNotStartedVisible, setContestNotStartedVisible] = useState(false);

    // Auto-close the "contest not started" dialog after 10 seconds
    useEffect(() => {
        if (!contestNotStartedVisible) return;
        const timer = setTimeout(() => setContestNotStartedVisible(false), 10000);
        return () => clearTimeout(timer);
    }, [contestNotStartedVisible]);

    // --- Effects ---
    useEffect(() => {
        // ALWAYS clear previous selections when landing on this page
        localStorage.removeItem('selectedExam');
        localStorage.removeItem('selectedSubject');

        const fetchProfile = async () => {
            setIsLoadingProfile(true);
            try {
                const profile = await getCandidateProfile();
                setCandidateProfile(profile);

                // Cache profile data
                localStorage.setItem('candidateProfile', JSON.stringify({
                    name: profile.name,
                    email: profile.email,
                    urn: profile.urn,
                    applicationNumber: profile.applicationNumber,
                    rollNumber: profile.rollNumber,
                    phoneNumber: profile.phoneNumber,
                    examDetails: profile.examDetails || [],
                }));

            } catch (error) {
                console.error('Failed to fetch candidate profile:', error);
                const cached = localStorage.getItem('candidateProfile');
                if (cached) {
                    setCandidateProfile(JSON.parse(cached));
                    toastRef.current?.show({ severity: 'warn', summary: 'Using Cached Data', detail: 'Showing cached profile data.' });
                } else {
                    toastRef.current?.show({ severity: 'error', summary: 'Error', detail: 'Unable to load profile.' });
                }
            } finally {
                setIsLoadingProfile(false);
            }
        };

        fetchProfile();
    }, []); // Run only on mount

    // --- Derived Data ---
    const candidateInfo = {
        appNo: candidateProfile?.applicationNumber || 'N/A',
        name: candidateProfile?.name || 'Candidate',
        rollNo: candidateProfile?.rollNumber || 'N/A',
        email: candidateProfile?.email || 'N/A',
        mobile: candidateProfile?.phoneNumber || 'N/A',
        urn: candidateProfile?.urn || '-',
    };

    // Build exam list from examDetails
    const examList = (candidateProfile?.examDetails || []).map(exam => ({
        id: exam.examIdentifier,
        label: exam.examIdentifier,
        examYear: exam.examYear,
        subjects: exam.subjects || [],
    }));

    // Get subjects for the selected exam
    const selectedExamDetail = examList.find(e => e.id === selectedExam) || null;
    const currentSubjectOptions = selectedExamDetail
        ? selectedExamDetail.subjects.map(sub => ({ label: sub, value: sub }))
        : [];

    const setOptions = ['A', 'B', 'C', 'D'];

    // --- Handlers ---
    const handleExamChange = (e) => {
        const value = e.value;
        setSelectedExam(value);
        setSelectedSubject(null);
        setLocalSelectedSet('');
        localStorage.setItem('selectedExam', value);
        localStorage.removeItem('selectedSubject');
        // Store examYear for selected exam
        const examDetail = examList.find(ex => ex.id === value);
        if (examDetail) {
            localStorage.setItem('selectedExamYear', examDetail.examYear);
        }
    };

    const handleSubjectChange = (e) => {
        const value = e.value;
        setSelectedSubject(value);
        localStorage.setItem('selectedSubject', value);
    };

    const handleSeriesSelect = async (code) => {
        if (!selectedSubject || !selectedExam) return;
        setLocalSelectedSet(code);
        setSelectedSet(code);
        setIsCheckingSet(true);

        const examYear = selectedExamDetail?.examYear || localStorage.getItem('selectedExamYear');

        try {
            const ack = await getAckDetails(selectedSubject, selectedExam, examYear);
            if (ack?.acknowledgementNo) {
                toastRef.current?.show({
                    severity: 'info',
                    summary: 'Already Submitted',
                    detail: 'You have already submitted representations for this subject. Redirecting...',
                    life: 3000
                });
                setTimeout(() => {
                    navigate('/candidate/success', {
                        state: {
                            examName: ack.examName,
                            examYear: ack.examYear,
                            set: ack.set,
                            totalQuestions: ack.totalContestsSubmitted,
                            submittedOn: ack.submittedAt,
                            referenceId: ack.acknowledgementNo,
                        },
                    });
                }, 1500);
                return;
            }
            // No prior submission — verify contest is open via key-answers
            await getKeyAnswers(code, selectedSubject, selectedExam, examYear);
            navigate('/candidate/questions');
        } catch {
            setContestNotStartedVisible(true);
        } finally {
            setIsCheckingSet(false);
        }
    };

    // --- UI Render ---
    if (isLoadingProfile) {
        return <FullPageSpinner />
    }

    return (
        <div className="set-selection-layout fade-in">
            <Toast ref={toastRef} />

            <ConfirmDialog
                visible={contestNotStartedVisible}
                onHide={() => setContestNotStartedVisible(false)}
                title="Representation Not Yet Started"
                message="The representation window for this exam has not started yet. Please try again later."
                confirmLabel="OK"
                onConfirm={() => setContestNotStartedVisible(false)}
                showCancelButton={false}
                showCloseIcon={false}
                showHeader={false}
                variant="info"
            />

            <div className="dashboard-header">
                <div className="header-content">
                    <h1>Representation on Question Paper</h1>
                    <p>Verify your details and select your exam, subject, and question paper series to raise representations on the question paper.</p>
                </div>
            </div>

            <div className="content-grid">

                {/* LEFT COLUMN: Candidate Details ONLY */}
                <div className="left-column">
                    <Card className="modern-card candidate-card">
                        <div className="card-header-custom">
                            <i className="pi pi-user"></i>
                            <h3>Candidate Profile</h3>
                        </div>
                        <div className="candidate-body">
                            <div className="avatar-section">
                                <div className="avatar-circle">{getInitials(candidateInfo.name)}</div>
                            </div>
                            <div className="info-grid">
                                <div className="info-box">
                                    <span className="info-label">Application No.</span>
                                    <span className="info-value highlight">{candidateInfo.appNo}</span>
                                </div>
                                <div className="info-box">
                                    <span className="info-label">Candidate Name</span>
                                    <span className="info-value">{candidateInfo.name}</span>
                                </div>
                                <div className="info-box">
                                    <span className="info-label">Roll Number</span>
                                    <span className="info-value">{candidateInfo.rollNo}</span>
                                </div>
                                <div className="info-box">
                                    <span className="info-label">Candidate URN</span>
                                    <span className="info-value">{candidateInfo.urn}</span>
                                </div>
                                <div className="info-box">
                                    <span className="info-label">Email Address</span>
                                    <span className="info-value">{candidateInfo.email}</span>
                                </div>
                                <div className="info-box">
                                    <span className="info-label">Mobile Number</span>
                                    <span className="info-value">{candidateInfo.mobile}</span>
                                </div>
                            </div>
                        </div>
                    </Card>
                </div>

                {/* RIGHT COLUMN: Exam, Subject & Series Selection */}
                <div className="right-column">
                    <Card className="modern-card selection-card">
                        <div className="card-header-custom">
                            <i className="pi pi-book"></i>
                            <h3>Paper Selection</h3>
                        </div>

                        <div className="form-layout">
                            <div className="field">
                                <label>1. Select Exam</label>
                                    <Dropdown
                                        value={selectedExam}
                                        onChange={handleExamChange}
                                        options={examList}
                                        optionLabel="label"
                                        optionValue="id"
                                        placeholder="Select Exam Paper"
                                        className="w-full"
                                        disabled={isCheckingSet}
                                    />
                            </div>

                            <div className="field">
                                <label>2. Select Subject</label>
                                    <Dropdown
                                        value={selectedSubject}
                                        onChange={handleSubjectChange}
                                        options={currentSubjectOptions}
                                        optionLabel="label"
                                        optionValue="value"
                                        placeholder={!selectedExam ? "First select an exam" : "Select Subject"}
                                        className="w-full"
                                        disabled={!selectedExam || isCheckingSet}
                                        emptyMessage="No subjects found"
                                    />
                            </div>

                            {/* Series Selection (Always visible, but disabled until subject is clear) */}
                            <div className="series-section fade-in">
                                <label>3. Select Question Paper Series</label>
                                <div className="series-grid">
                                    {setOptions.map((code) => {
                                        const isSelected = localSelectedSet === code;
                                        const isDisabled = !selectedSubject || isCheckingSet;
                                        const isLoading = isCheckingSet && localSelectedSet === code;

                                        return (
                                            <div
                                                key={code}
                                                className={`series-tile ${isSelected ? 'selected' : ''} ${isDisabled ? 'disabled' : 'p-ripple'} ${isLoading ? 'loading' : ''}`}
                                                onClick={() => !isDisabled && handleSeriesSelect(code)}
                                                tabIndex={isDisabled ? -1 : 0}
                                                title={isDisabled ? "First select the subject" : `Select Series ${code}`}
                                            >
                                                <span className="series-label">Series</span>
                                                <span className="series-letter">
                                                    {isLoading ? <i className="pi pi-spin pi-spinner" /> : code}
                                                </span>
                                                {!isDisabled && <Ripple />}
                                            </div>
                                        );
                                    })}
                                </div>
                            </div>
                        </div>
                    </Card>
                </div>

                <Card className="modern-card instructions-card">
                    <div className="card-header-custom">
                        <i className="pi pi-info-circle"></i>
                        <h3>Instructions</h3>
                    </div>
                    <ul className="instruction-list">
                        <li>Select your Exam and Subject from the dropdown menu.</li>
                        <li><strong>Ensure the Question Paper Series exactly matches your physical booklet</strong> before proceeding.</li>
                        <li>You may represent multiple questions in a single attempt. Please save your selected questions as drafts and submit them together, as <strong>only one final submission is permitted per subject</strong>.</li>
                        <li>If you have already submitted representations for a subject, you will be automatically redirected to your acknowledgement and submission summary.</li>
                    </ul>
                </Card>

            </div>
        </div>
    );
};

export default SetSelection;