import React, { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { Button } from 'primereact/button';
import { useSetAtom } from 'jotai';
import { objectionCartAtom } from '@qpr/store/jotai/candidateAtoms';
import { getAckDetails } from '@qpr/utils/candidateApi'; // 1. Import API
import './ContestSuccess.scss';

const ContestSuccess = () => {
    const navigate = useNavigate();
    const location = useLocation();
    const setCart = useSetAtom(objectionCartAtom);

    // Initial State (Empty/Loading state)
    const [submissionData, setSubmissionData] = useState({
        examName: '-',
        totalQuestions: 0,
        submittedOn: null,
        referenceId: 'Loading...',
        candidateName: '-',
        candidateEmail: '-',
        candidateUrn: '-'
    });

    useEffect(() => {
        setCart([]); // Clear cart on mount

        const fetchAckDetails = async () => {
            try {
                // Optimistic update from navigation state if available
                if (location.state) {
                    setSubmissionData(prev => ({ ...prev, ...location.state }));
                }

                const selectedSubject = (() => {
                    try { return localStorage.getItem('selectedSubject') || null; } catch { return null; }
                })();
                const selectedExamIdentifier = (() => {
                    try { return localStorage.getItem('selectedExam') || null; } catch { return null; }
                })();
                const selectedExamYear = (() => {
                    try { return localStorage.getItem('selectedExamYear') || null; } catch { return null; }
                })();

                const response = await getAckDetails(selectedSubject, selectedExamIdentifier, selectedExamYear);
                console.log("Ack Details Response:", response);

                // Map API response to Component State using CORRECT field names
                setSubmissionData({
                    examName: response.examName ? `${response.examName} - ${response.examYear}` : 'CSE(P) - 2025',

                    totalQuestions: response.totalContestsSubmitted || 0,

                    submittedOn: response.submittedAt || new Date(),

                    referenceId: response.acknowledgementNo || 'PENDING',

                    candidateName: response.candidateName || '-',
                    candidateEmail: response.candidateEmail || '-',
                    candidateUrn: response.candidateUrn || '-'
                });

            } catch (error) {
                console.error("Failed to fetch acknowledgement details", error);
                // Fallback logic relies on initial state or navigation state
            }
        };

        fetchAckDetails();
    }, [setCart, location.state]);

    const formatDate = (date) => {
        if (!date) return '-';

        return new Intl.DateTimeFormat('en-IN', {
            timeZone: 'Asia/Kolkata',
            day: '2-digit',
            month: 'short',
            year: 'numeric',
            hour: '2-digit',
            minute: '2-digit',
            hour12: true
        }).format(new Date(date));
    };


    const handlePrint = () => {
        window.print();
    };

    return (
        <div className="success-page-container">

            {/* <div className="page-header no-print">
                <Button 
                    icon="pi pi-arrow-left" 
                    className="btn-back" 
                    text 
                    onClick={() => navigate('/candidate/dashboard')} 
                />
                <h2>Representation Summary</h2>
            </div> */}

            <div className="success-banner">
                <div className="banner-icon-wrapper">
                    <i className="pi pi-check-circle"></i>
                </div>
                <div className="banner-content">
                    <h3 className="banner-title">Representation Submitted Successfully</h3>
                    <p className="banner-desc">
                        Your representation submission has been recorded.<br />
                        No further changes can be made at this stage.
                    </p>
                </div>
            </div>

            {/* Acknowledgement Section */}
            <div className="acknowledgement-section">
                <div className="ack-details">
                    <span className="ack-label">Acknowledgement Reference No.</span>
                    <div className="ack-number-badge">
                        {submissionData.referenceId}
                    </div>
                    <span className="ack-subtext">Please quote this for future correspondence</span>
                </div>
            </div>

            <div className="info-card">
                <div className="card-header">
                    <h3>Submission Summary</h3>
                </div>
                <div className="card-body">
                    <div className="summary-row">
                        <span className="label">Candidate Name :</span>
                        <span className="value">{submissionData.candidateName}</span>
                    </div>
                    <div className="summary-row">
                        <span className="label">Candidate Email :</span>
                        <span className="value">{submissionData.candidateEmail}</span>
                    </div>
                    <div className="summary-row">
                        <span className="label">Candidate URN :</span>
                        <span className="value">{submissionData.candidateUrn}</span>
                    </div>
                    <div className="summary-row">
                        <span className="label">Exam :</span>
                        <span className="value">{submissionData.examName}</span>
                    </div>
                    <div className="summary-row">
                        <span className="label">Total representations submitted :</span>
                        <span className="value">{submissionData.totalQuestions}</span>
                    </div>
                    <div className="summary-row">
                        <span className="label">Submitted on :</span>
                        <span className="value">{formatDate(submissionData.submittedOn)}</span>
                    </div>
                </div>
            </div>

            <div className="footer-action no-print">
                <Button
                    label="Print Acknowledgement"
                    icon="pi pi-print"
                    className="btn-print"
                    onClick={handlePrint}
                />
                <Button
                    label="Represent Another Subject"
                    icon="pi pi-home" /* Optional: adding a home icon looks nice here */
                    className="btn-dashboard"
                    onClick={() => navigate('/candidate/dashboard')}
                />
            </div>

        </div>
    );
};

export default ContestSuccess;