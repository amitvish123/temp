import { NavLink, useLocation } from 'react-router-dom';

const ViewerSidebar = () => {
    const location = useLocation();
    const onContestSummary = location.pathname.startsWith('/viewer/contest-summary');
    const onReports = location.pathname.startsWith('/viewer/reports');
    const repStatusActive =
        location.pathname === '/viewer' ||
        location.pathname.startsWith('/viewer/representation-status');

    return (
        <aside className="viewer-sidebar">
            <div className="viewer-sidebar__brand">
                <i className="pi pi-shield" />
                <span>Viewer Console</span>
            </div>

            <nav className="viewer-sidebar__nav" aria-label="Viewer sections">
                <NavLink
                    to="/viewer/representation-status"
                    className={() => `viewer-sidebar__item${repStatusActive ? ' is-active' : ''}`}
                >
                    <i className="pi pi-chart-bar" />
                    <span>Representation Status</span>
                </NavLink>

                {onContestSummary && (
                    <NavLink
                        to="/viewer/contest-summary"
                        state={location.state}
                        className={() => `viewer-sidebar__item viewer-sidebar__item--child${onContestSummary ? ' is-active' : ''}`}
                    >
                        <i className="pi pi-list" />
                        <span>Contest Summary</span>
                    </NavLink>
                )}

                {onReports && (
                    <NavLink
                        to="/viewer/reports"
                        className={() => `viewer-sidebar__item viewer-sidebar__item--child${onReports ? ' is-active' : ''}`}
                    >
                        <i className="pi pi-file" />
                        <span>Reports</span>
                    </NavLink>
                )}
            </nav>
        </aside>
    );
};

export default ViewerSidebar;
