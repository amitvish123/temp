//added  by sunil c.
import { getCandidateProfile } from '@/modules/qpr/utils/candidateApi';
import { ROUTES } from '@/common/constants/app';
export const handleCandidateAccess = async ({
    candidateLogin,
    navigate,
    token
  }) => {
    const profile = await getCandidateProfile(token);
    const profileData = {
      name: profile.name,
      email: profile.email,
      urn: profile.urn,
      applicationNumber: profile.applicationNumber,
      rollNumber: profile.rollNumber,
      phoneNumber: profile.phoneNumber,
      examDetails: profile.examDetails || [],
    };
    await candidateLogin({ token, profile: profileData });
    navigate(ROUTES.CANDIDATE_DASHBOARD, { replace: true });
  };