import { Outlet } from 'react-router-dom';

const MainContentWrapper = () => {
  return (
    <div className="main-content-wrapper">
      <div className="main-content">
        <Outlet />
      </div>
       
    </div>
  );
};

export default MainContentWrapper;

