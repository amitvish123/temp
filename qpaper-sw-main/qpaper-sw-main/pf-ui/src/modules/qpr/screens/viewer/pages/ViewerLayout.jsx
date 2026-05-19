import { Outlet } from 'react-router-dom';
import ViewerSidebar from '../components/ViewerSidebar';

import '../styles/ViewerLayout.scss';

const ViewerLayout = () => (
    <div className="viewer-shell">
        <ViewerSidebar />
        <div className="viewer-content">
            <Outlet />
        </div>
    </div>
);

export default ViewerLayout;
