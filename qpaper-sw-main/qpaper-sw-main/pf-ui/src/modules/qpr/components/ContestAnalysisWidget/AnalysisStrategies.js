import { 
  getGroupedContests, getContestGroupDetails, 
  getGroupedContestsByReason, getReasonGroupDetails 
} from '@/modules/qpr/utils/sharedApi';

export const ANALYSIS_CONFIG = {
  CLAIM: {
    type: 'CLAIM',
    summaryApi: getGroupedContests,
    
    // --- EXPLICITLY DEFINED PAGINATION PARAMS ---
    detailApi: (masterQnCode, groupId, option, page, size) => 
        getContestGroupDetails(masterQnCode, groupId, option, page, size),
        
    labels: {
      headerPrefix: "Claimed",
      footerMore: "references",
      viewAction: "References"
    },
    mapSummary: (data) => (data || []).map(g => ({
      displayName: g.displayName,
      contestCount: g.contestCount,
      groupId: g.groupId
    }))
  },
  REASON: {
    type: 'REASON',
    summaryApi: getGroupedContestsByReason,
    
    // --- EXPLICITLY DEFINED PAGINATION PARAMS ---
    detailApi: (masterQnCode, groupId, option, page, size) => 
        getReasonGroupDetails(masterQnCode, groupId, option, page, size),
        
    labels: {
      headerPrefix: "Reasons for",
      footerMore: "reasons",
      viewAction: "Reasons"
    },
    mapSummary: (data) => (data || []).map(g => ({
      displayName: g.reasonText || g.displayName,
      contestCount: g.count || g.contestCount,
      groupId: g.reasonId || g.groupId || g.reasonText 
    }))
  }
};