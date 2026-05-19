import React from 'react';
import { Navigate } from 'react-router-dom';

// Common Components
import { FullPageSpinner } from '@/common/components/FullPageSpinner';


// --- Lazy Load QPR Screens ---

// Candidate
const SetSelection = React.lazy(() => import('@/modules/qpr/screens/candidate/SetSelection/SetSelection'));
const QuestionList = React.lazy(() => import('@/modules/qpr/screens/candidate/QuestionList/QuestionList'));
const ReviewSummary = React.lazy(() => import('@/modules/qpr/screens/candidate/ReviewSummary/ReviewSummary'));
const ObjectionFrom = React.lazy(() => import('@/modules/qpr/screens/candidate/ObjectionForm/ObjectionForm'));
const ContestSuccess = React.lazy(() => import('@/modules/qpr/screens/candidate/ReviewSummary/ContestSuccess'));

// Admin
const AdminDashboard = React.lazy(() => import('@/modules/qpr/screens/admin/pages/AdminDashboard'));
const AdminLanding = React.lazy(() => import('@/modules/qpr/screens/admin/pages/AdminExamSelectionPage'));
const SetMapping = React.lazy(() => import('@/modules/qpr/screens/admin/pages/SetMappingPage'));
const Reports = React.lazy(() => import('@/modules/qpr/screens/admin/pages/ReportPage'));
const AdminRepresentationStatus = React.lazy(() => import('@/modules/qpr/screens/admin/pages/AdminRepresentationStatusPage'));

// Expert
const ExpertDashboard = React.lazy(() => import('@/modules/qpr/screens/expert/pages/ExpertDashboard'));
const ExpertReviewPage = React.lazy(() => import('@/modules/qpr/screens/expert/pages/ExpertReviewPage'));

// Approver 
const ApproverDashboard = React.lazy(() => import('@/modules/qpr/screens/approver/pages/ApproverDashboard'));
const ApproverReviewPage = React.lazy(() => import('@/modules/qpr/screens/approver/pages/ApproverReviewPage'));
// const ApproverSummary = React.lazy(() => import('@/modules/qpr/screens/approver/ApproverDashboard/ApproverSummary'));

// Super Admin
const SuperAdminConsole = React.lazy(() => import('@/modules/qpr/screens/superadmin/pages/SuperAdminConsole'));
const AdminAssignmentPage = React.lazy(() => import('@/modules/qpr/screens/superadmin/pages/AdminAssignmentPage'));
const SubjectContestSummaryPage = React.lazy(() => import('@/modules/qpr/screens/superadmin/pages/SubjectContestSummaryPage'));

// Viewer
const ViewerLayout = React.lazy(() => import('@/modules/qpr/screens/viewer/pages/ViewerLayout'));
const ViewerRepresentationStatus = React.lazy(() => import('@/modules/qpr/screens/viewer/pages/ViewerRepresentationStatusPage'));


/**
 * QPR Module Routes
 * Contains all routes specific to the QPR (Question Paper Representation) module
 */
export const qprRoutes = [
  // 1. Candidate Workflow
  {
    path: 'candidate',
    children: [
      {
        path: 'dashboard',
        element: <React.Suspense fallback={<FullPageSpinner />}><SetSelection /></React.Suspense>
      },
      {
        path: 'questions',
        element: <React.Suspense fallback={<FullPageSpinner />}><QuestionList /></React.Suspense>
      },
      {
        path: 'objection/:questionId', 
        element: <React.Suspense fallback={<FullPageSpinner />}><ObjectionFrom /></React.Suspense>
      },
      {
        path: 'review',
        element: <React.Suspense fallback={<FullPageSpinner />}><ReviewSummary /></React.Suspense>
      },
      {
        path: 'success',
        element: <React.Suspense fallback={<FullPageSpinner />}><ContestSuccess /></React.Suspense>
      }
    ]
  },

  // 2. Admin Workflow
  {
    path: 'admin',
    children: [
      {
        index: true,
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <AdminLanding />
          </React.Suspense>
        ),
      },
      {
        path: 'mapping',
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <SetMapping />
          </React.Suspense>
        )
      },
      {
        path: 'dashboard',
        element: <React.Suspense fallback={<FullPageSpinner />}><AdminDashboard /></React.Suspense>
      },
      {
        path: 'reports',
        element: <React.Suspense fallback={<FullPageSpinner />}><Reports /></React.Suspense>
      },
      {
        path: 'representation-status',
        element: <React.Suspense fallback={<FullPageSpinner />}><AdminRepresentationStatus /></React.Suspense>
      },
      {
        path: 'contest-summary',
        element: <React.Suspense fallback={<FullPageSpinner />}><SubjectContestSummaryPage /></React.Suspense>
      }
    ]
  },

  // 3. Expert Workflow
  {
    path: 'expert',
    children: [
      { index: true, element: <Navigate to="dashboard" replace /> },
      {
        path: 'dashboard',
        element: <React.Suspense fallback={<FullPageSpinner />}><ExpertDashboard /></React.Suspense>
      },
      {
        path: 'review/:questionId',
        element: <React.Suspense fallback={<FullPageSpinner />}><ExpertReviewPage /></React.Suspense>
      }
    ]
  },

  // 4. Approver Workflow
  {
    path: 'approver',
    children: [
      { index: true, element: <Navigate to="dashboard" replace /> },
      {
        path: 'dashboard',
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <ApproverDashboard />
          </React.Suspense>
        )
      },
      // {
      //   path: 'summary',
      //   element: (
      //     <React.Suspense fallback={<FullPageSpinner />}>
      //       <ApproverSummary />
      //     </React.Suspense>
      //   )
      // },
      {
        path: 'review/:questionId',
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <ApproverReviewPage />
          </React.Suspense>
        )
      }
    ]
  },

  // 5. Super Admin Workflow
  {
    path: 'super-admin',
    children: [
      {
        index: true,
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <SuperAdminConsole />
          </React.Suspense>
        )
      },
      
      {
        path: 'assignments',
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
             <AdminAssignmentPage />
          </React.Suspense>
        )
      },
      {
        path: 'contest-summary',
        element: (
          <React.Suspense fallback={<FullPageSpinner />}>
            <SubjectContestSummaryPage />
          </React.Suspense>
        )
      }
    ]
  },

  // 6. Viewer Workflow
  {
    path: 'viewer',
    element: (
      <React.Suspense fallback={<FullPageSpinner />}>
        <ViewerLayout />
      </React.Suspense>
    ),
    children: [
      { index: true, element: <Navigate to="representation-status" replace /> },
      {
        path: 'representation-status',
        element: <React.Suspense fallback={<FullPageSpinner />}><ViewerRepresentationStatus /></React.Suspense>
      },
      {
        path: 'contest-summary',
        element: <React.Suspense fallback={<FullPageSpinner />}><SubjectContestSummaryPage /></React.Suspense>
      },
      {
        path: 'reports',
        element: <React.Suspense fallback={<FullPageSpinner />}><Reports /></React.Suspense>
      }
    ]
  }
];