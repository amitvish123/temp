import React, { useEffect, useMemo, useState } from 'react';
import { useAtom, useSetAtom } from 'jotai';
import { useNavigate } from 'react-router-dom';
import { Dropdown } from 'primereact/dropdown';
import { Button } from 'primereact/button';

import { adminSelectedExamAtom, adminSelectedSubjectAtom, adminSelectedSubjectCodeAtom, adminQuestionsListAtom } from '@qpr/store/jotai/adminAtoms';
import { getAllExams } from '@qpr/utils/adminApi';
import { FullPageSpinner } from '@/common/components/FullPageSpinner';

import '../styles/AdminExamSelectionPage.scss';

const getInitials = (user) => {
  if (!user) return '';
  const fullName = `${user.firstName || ''} ${user.lastName || ''}`.trim();
  const fallback = user.username || 'User';
  const base = fullName || fallback;
  const parts = base.split(/\s+/);
  if (parts.length === 1) {
    return parts[0].charAt(0).toUpperCase();
  }
  const first = parts[0].charAt(0);
  const last = parts[parts.length - 1].charAt(0);
  return `${first}${last}`.toUpperCase();
};

const AdminExamSelectionPage = () => {
  const navigate = useNavigate();

  // Shared selection across admin screens
  const [selectedExamKey, setSelectedExamKey] = useAtom(adminSelectedExamAtom);
  const [selectedSubjectKey, setSelectedSubjectKey] = useAtom(adminSelectedSubjectAtom);
  const [, setSelectedSubjectCode] = useAtom(adminSelectedSubjectCodeAtom);
  const setQuestions = useSetAtom(adminQuestionsListAtom);

  const [userDetails, setUserDetails] = useState(null);
  const [exams, setExams] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Load user details from localStorage
  useEffect(() => {
    try {
      const userDetailsStr = localStorage.getItem('userDetails');
      if (userDetailsStr) {
        setUserDetails(JSON.parse(userDetailsStr));
      }
    } catch (e) {
      console.error('Error reading userDetails from storage:', e);
    }
  }, []);

  // Fetch exams and validate any previously stored selection
  useEffect(() => {
    const fetchExams = async () => {
      setLoading(true);
      setError('');
      try {
        const response = await getAllExams();
        const examsData = Array.isArray(response) ? response : [];
        setExams(examsData);

        // Validate the atom values (restored from sessionStorage) against live exam data.
        // Clear selections that no longer exist in the API response.
        if (selectedExamKey && examsData.length > 0) {
          const exam = examsData.find((e) => e.examIdentifier === selectedExamKey);
          if (!exam) {
            setSelectedExamKey(null);
            setSelectedSubjectKey(null);
            setSelectedSubjectCode(null);
          } else if (selectedSubjectKey) {
            const subjectExists = Array.isArray(exam.subjects) &&
              exam.subjects.some((s) => s.name === selectedSubjectKey);
            if (!subjectExists) {
              setSelectedSubjectKey(null);
              setSelectedSubjectCode(null);
            }
          }
        }
      } catch (err) {
        console.error('Error fetching exams for admin landing:', err);
        setError(err.message || 'Failed to load exams. Please try again.');
        setExams([]);
      } finally {
        setLoading(false);
      }
    };

    fetchExams();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []); // Run only once on mount

  // API structure: exam { id, examName, examYear, examIdentifier, examDate, examCode, subjects }
  // subject { id, name, subjectCode, totalNoOfQuestions, minExpertsToBeAssigned, maximumExpertsAllowed }
  const examOptions = useMemo(
    () => {
      return exams
        .filter((exam) => exam.examIdentifier) // Only show exams with examIdentifier
        .map((exam) => {
          // Use examIdentifier as the key
          const key = exam.examIdentifier;
          // Show examIdentifier in label for clarity
          const label = `${exam.examName || ''} ${exam.examYear || ''} (${exam.examIdentifier})`.trim();
          return { label, value: key, examId: exam.id };
        });
    },
    [exams],
  );

  const subjectOptions = useMemo(() => {
    if (!selectedExamKey) return [];
    // Match ONLY by examIdentifier since that's what we use as the key
    const exam = exams.find((e) => e.examIdentifier === selectedExamKey);
    if (!exam || !Array.isArray(exam.subjects)) return [];
    return exam.subjects.map((sub) => ({
      label: sub.name,
      value: sub.name,
      id: sub.id,
      subjectCode: sub.subjectCode,
    }));
  }, [exams, selectedExamKey]);

  const handleExamChange = (e) => {
    const key = e.value;
    setSelectedExamKey(key);
    setSelectedSubjectKey(null);
    setSelectedSubjectCode(null);
    setQuestions([]);
  };

  const handleSubjectChange = (e) => {
    const subjectName = e.value;
    setSelectedSubjectKey(subjectName);
    setQuestions([]);

    const subjectMeta = subjectOptions.find((s) => s.value === subjectName);
    if (subjectMeta?.subjectCode != null) {
      setSelectedSubjectCode(subjectMeta.subjectCode);
    }
  };

  const handleReset = () => {
    setSelectedExamKey(null);
    setSelectedSubjectKey(null);
    setSelectedSubjectCode(null);
    setQuestions([]);
  };

  const canProceed = !!selectedExamKey && !!selectedSubjectKey;

  const handleProceed = () => {
    if (!canProceed) return;
    navigate('/admin/mapping');
  };
  //added by sunil c.
  const handleGenerateReport = () => {
    if (!canProceed) return;
    navigate('/admin/reports');
  };

  if (loading) {
    return <FullPageSpinner />;
  }

  return (
    <div className="admin-landing-page">
      <div className="admin-landing-shell">
        <div className="admin-landing-card">
          {/* Header */}
          <header className="admin-landing-header">
            <div className="header-left">
              <span className="header-title">EXAM &amp; SUBJECT SELECTION</span>
              <span className="employee-id">
                Employee ID : {userDetails?.username || '---'}
              </span>
            </div>
          </header>

          <main className="admin-landing-content">
            {/* Welcome row */}
            <section className="welcome-row">
              <div className="welcome-avatar">
                <div className="avatar-initials" aria-hidden="true">
                  {getInitials(userDetails)}
                </div>
              </div>
              <div className="welcome-copy">
                <h2 className="welcome-title">
                  Welcome,{' '}
                  {`${userDetails?.firstName || ''} ${userDetails?.lastName || ''}`.trim() ||
                    'Admin'}
                </h2>
                <p className="welcome-subtitle">
                  Manage exams, subjects and assignments.
                </p>
              </div>
            </section>

            {/* User detail grid */}
            <section className="user-details-card">
              <div className="user-details-header">
                <span>Your Details</span>
              </div>
              <div className="user-details-body">
                <div className="user-details-grid">
                  <div className="detail-item">
                    <label>Full Name</label>
                    <span className="value">
                      {`${userDetails?.firstName || ''} ${
                        userDetails?.lastName || ''
                      }`.trim() || '---'}
                    </span>
                  </div>
                  <div className="detail-item">
                    <label>Mobile Number</label>
                    <span className="value">{userDetails?.phoneNo || '---'}</span>
                  </div>
                  <div className="detail-item">
                    <label>Username</label>
                    <span className="value">{userDetails?.username || '---'}</span>
                  </div>
                  <div className="detail-item">
                    <label>Designation</label>
                    <span className="value">{userDetails?.designation || '---'}</span>
                  </div>
                  <div className="detail-item">
                    <label>Organisation</label>
                    <span className="value">{userDetails?.organization || '---'}</span>
                  </div>
                </div>
              </div>
            </section>

            {/* Exam & Subject selection */}
            <section className="selection-section">
              <div className="selection-grid">
                <div className="selection-item">
                  <label className="field-label">
                    Select Exam
                    <span className="required-asterisk">*</span>
                  </label>
                  <span className="field-help">
                    Choose the examination series for which you are configuring questions.
                  </span>
                  <Dropdown
                    value={selectedExamKey}
                    onChange={handleExamChange}
                    options={examOptions}
                    optionLabel="label"
                    optionValue="value"
                    placeholder="Select Exam"
                    className="selection-dropdown"
                  />
                </div>
                <div className="selection-item">
                  <label className="field-label">
                    Select subject
                    <span className="required-asterisk">*</span>
                  </label>
                  <span className="field-help">
                    Subjects are filtered based on the selected examination.
                  </span>
                  <Dropdown
                    value={selectedSubjectKey}
                    onChange={handleSubjectChange}
                    options={subjectOptions}
                    optionLabel="label"
                    optionValue="value"
                    placeholder={selectedExamKey ? 'Select Subject' : 'Select an exam first'}
                    className="selection-dropdown"
                    disabled={!selectedExamKey || subjectOptions.length === 0}
                    emptyMessage="No subjects available for this exam"
                  />
                </div>
              </div>

              {error && <div className="error-text">{error}</div>}

              <div className="actions-row">
                <button
                  type="button"
                  className="link-button"
                  onClick={handleReset}
                >
                  Reset Selection
                </button>
                {/* commented by sunil c. to add generate reports button */}
                {/* <Button
                  label="Proceed to question management"
                  className="proceed-button"
                  onClick={handleProceed}
                  disabled={!canProceed}
                /> */}
                {/* added by sunil c */}
              <div className="actions-right">
              <Button
                label="Representation Status"
                icon="pi pi-chart-bar"
                className="proceed-button proceed-button--secondary"
                onClick={() => navigate('/admin/representation-status')}
              />
              <Button
                label="Generate Reports"
                className="proceed-button"
                onClick={handleGenerateReport}
                disabled={!canProceed}
              />
              <Button
                label="Representation management"
                className="proceed-button"
                onClick={handleProceed}
                disabled={!canProceed}
              />
            </div>
              </div>
            </section>
          </main>
        </div>
      </div>
    </div>
  );
};

export default AdminExamSelectionPage;