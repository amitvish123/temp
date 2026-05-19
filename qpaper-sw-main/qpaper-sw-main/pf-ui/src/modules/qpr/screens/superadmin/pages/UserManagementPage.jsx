import React, { useEffect, useMemo, useRef, useState } from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { InputText } from 'primereact/inputtext';
import { Toast } from 'primereact/toast';

import { searchUsersByRoles, lockUnlockUser, resetPassword } from '@/modules/qpr/utils/superAdminApi';
import ConfirmDialog from '@/common/components/ConfirmDialog/ConfirmDialog';

/**
 * User Management table for Super Admin.
 * When embedded, only renders the card; when standalone, wraps in console layout.
 */
const UserManagementPage = ({ embedded = false, toastRef: externalToastRef }) => {
    const localToastRef = useRef(null);
    const toastRef = externalToastRef || localToastRef;

    const [users, setUsers] = useState([]);
    const [userSearch, setUserSearch] = useState('');
    const [isUsersLoading, setIsUsersLoading] = useState(false);
    const [userFirst, setUserFirst] = useState(0);
    const [userRows, setUserRows] = useState(10);
    const [resetDialogVisible, setResetDialogVisible] = useState(false);
    const [resetTargetUser, setResetTargetUser] = useState(null);
    const [isResetting, setIsResetting] = useState(false);
    const [unlockDialogVisible, setUnlockDialogVisible] = useState(false);
    const [unlockTargetUser, setUnlockTargetUser] = useState(null);
    const [isUnlocking, setIsUnlocking] = useState(false);

    useEffect(() => {
        const fetchUsers = async () => {
            setIsUsersLoading(true);
            try {
                const rawUsers = await searchUsersByRoles();
                const mapped = (rawUsers || []).map((u, index) => ({
                    id: u.uuid,
                    srNo: index + 1,
                    firstName: u.firstName || '',
                    lastName: u.lastName || '',
                    username: u.username || u.emailId || '',
                    roles: Array.isArray(u.roleIds) ? u.roleIds.join(', ') : '',
                    isLocked: !!u.isLocked,
                }));
                setUsers(mapped);
            } catch (error) {
                console.error('Failed to load users', error);
                const msg = error?.message || (error && String(error)) || 'Failed to load users.';
                toastRef.current?.show({
                    severity: 'error',
                    summary: 'Error',
                    detail: msg,
                });
            } finally {
                setIsUsersLoading(false);
            }
        };

        fetchUsers();
    }, []);

    const filteredUsers = useMemo(() => {
        const q = userSearch.trim().toLowerCase();
        if (!q) return users;
        return users.filter((u) => {
            const fullName = `${u.firstName} ${u.lastName}`.trim().toLowerCase();
            return (
                fullName.includes(q) ||
                (u.username || '').toLowerCase().includes(q) ||
                (u.roles || '').toLowerCase().includes(q)
            );
        });
    }, [users, userSearch]);

    const openResetDialog = (user) => {
        setResetTargetUser(user);
        setResetDialogVisible(true);
    };

    const hideResetDialog = () => {
        if (isResetting) return;
        setResetDialogVisible(false);
        setResetTargetUser(null);
    };

    const handleConfirmReset = async () => {
        if (!resetTargetUser) return;

        const username = resetTargetUser.username || '';
        if (!username) {
            toastRef.current?.show({
                severity: 'warn',
                summary: 'Cannot reset',
                detail: 'No username for this user.',
            });
            return;
        }

        try {
            setIsResetting(true);
            await resetPassword(username);
            toastRef.current?.show({
                severity: 'success',
                summary: 'Password reset',
                detail: `Password has been reset for ${username}.`,
                life: 3000,
            });
        } catch (error) {
            const msg = error?.message || (error && String(error)) || 'Failed to reset password.';
            toastRef.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: msg,
            });
        } finally {
            setIsResetting(false);
            setResetDialogVisible(false);
            setResetTargetUser(null);
        }
    };

    const resetPasswordBodyTemplate = (rowData) => (
        <button
            type="button"
            className="user-reset-password-link"
            onClick={() => openResetDialog(rowData)}
        >
            Reset
        </button>
    );

    const openUnlockDialog = (user) => {
        setUnlockTargetUser(user);
        setUnlockDialogVisible(true);
    };

    const hideUnlockDialog = () => {
        if (isUnlocking) return;
        setUnlockDialogVisible(false);
        setUnlockTargetUser(null);
    };

    const handleConfirmUnlock = async () => {
        if (!unlockTargetUser) return;

        const username = unlockTargetUser.username || '';
        if (!username) {
            toastRef.current?.show({
                severity: 'warn',
                summary: 'Cannot unlock',
                detail: 'No username for this user.',
            });
            return;
        }

        try {
            setIsUnlocking(true);
            const currentlyLocked = !!unlockTargetUser.isLocked;
            const nextLockState = !currentlyLocked; // true => lock, false => unlock

            await lockUnlockUser(username, nextLockState);

            setUsers((prev) =>
                prev.map((u) =>
                    u.id === unlockTargetUser.id ? { ...u, isLocked: nextLockState } : u
                )
            );

            toastRef.current?.show({
                severity: 'success',
                summary: nextLockState ? 'User locked' : 'User unlocked',
                detail: `User ${username} has been ${nextLockState ? 'locked' : 'unlocked'}.`,
                life: 3000,
            });
        } catch (error) {
            const msg = error?.message || (error && String(error)) || 'Failed to unlock user.';
            toastRef.current?.show({
                severity: 'error',
                summary: 'Error',
                detail: msg,
            });
        } finally {
            setIsUnlocking(false);
            setUnlockDialogVisible(false);
            setUnlockTargetUser(null);
        }
    };

    const unlockBodyTemplate = (rowData) => {
        const isLocked = !!rowData.isLocked;
        const label = isLocked ? 'Unlock' : 'Lock';

        return (
            <button
                type="button"
                className="user-reset-password-link"
                onClick={() => openUnlockDialog(rowData)}
            >
                {label}
            </button>
        );
    };

    const tableSection = (
        <section className="console-section-card user-section">
            <div className="section-header">
                <h2 className="section-title">User Management</h2>
                <div className="section-toolbar">
                    <div className="search-wrap">
                        <i className="pi pi-search search-icon" />
                        <InputText
                            value={userSearch}
                            onChange={(e) => {
                                setUserSearch(e.target.value);
                                setUserFirst(0);
                            }}
                            placeholder="Search by name, username or role"
                            className="search-input"
                        />
                    </div>
                </div>
            </div>
            <div className="section-table-wrap">
                <DataTable
                    value={filteredUsers}
                    dataKey="id"
                    className="console-datatable user-datatable"
                    paginator
                    rows={userRows}
                    first={userFirst}
                    onPage={(e) => {
                        setUserFirst(e.first);
                        setUserRows(e.rows);
                    }}
                    rowsPerPageOptions={[10, 50, 100]}
                    paginatorTemplate="FirstPageLink PrevPageLink PageLinks NextPageLink LastPageLink RowsPerPageDropdown"
                    loading={isUsersLoading}
                    sortMode="multiple"
                    removableSort
                    stripedRows
                    scrollable
                    scrollHeight="flex"
                    emptyMessage={isUsersLoading ? 'Loading users...' : 'No users found.'}
                >
                    <Column field="srNo" header="Sr. No." style={{ width: '8%' }} sortable />
                    <Column field="firstName" header="First Name" sortable />
                    <Column field="lastName" header="Last Name" sortable />
                    <Column field="username" header="Username" sortable />
                    <Column field="roles" header="Role" sortable />
                    <Column
                        header="Reset Password"
                        body={resetPasswordBodyTemplate}
                        style={{ width: '14%' }}
                    />
                    <Column
                        header="Action"
                        body={unlockBodyTemplate}
                        style={{ width: '10%' }}
                    />
                </DataTable>
            </div>
        </section>
    );

    const resetPasswordDialog = (
        <ConfirmDialog
            visible={resetDialogVisible}
            onHide={hideResetDialog}
            title="Reset Password"
            message={
                resetTargetUser
                    ? `Are you sure you want to reset the password for ${resetTargetUser.username || resetTargetUser.firstName || 'this user'}?`
                    : 'Are you sure you want to reset the password for this user?'
            }
            cancelLabel="No"
            confirmLabel="Yes, Reset"
            onConfirm={handleConfirmReset}
            onCancel={hideResetDialog}
            loading={isResetting}
            disabled={isResetting}
            variant="info"
        />
    );

    const unlockDialog = (
        <ConfirmDialog
            visible={unlockDialogVisible}
            onHide={hideUnlockDialog}
            title={unlockTargetUser && unlockTargetUser.isLocked ? 'Unlock User' : 'Lock User'}
            message={
                unlockTargetUser
                    ? `Are you sure you want to ${
                          unlockTargetUser.isLocked ? 'unlock' : 'lock'
                      } ${unlockTargetUser.username || unlockTargetUser.firstName || 'this user'}?`
                    : 'Are you sure you want to change lock status for this user?'
            }
            cancelLabel="No"
            confirmLabel={unlockTargetUser && unlockTargetUser.isLocked ? 'Yes, Unlock' : 'Yes, Lock'}
            onConfirm={handleConfirmUnlock}
            onCancel={hideUnlockDialog}
            loading={isUnlocking}
            disabled={isUnlocking}
            variant="info"
        />
    );

    if (embedded) {
        // Toast comes from parent layout
        return (
            <>
                {tableSection}
                {resetPasswordDialog}
                {unlockDialog}
            </>
        );
    }

    return (
        <div className="super-admin-console-wrapper">
            {!externalToastRef && <Toast ref={toastRef} />}
            <div className="super-admin-console">
                <div className="dashboard-header">
                    <h2 className="console-page-title">User Management</h2>
                </div>
                <div className="console-body">
                    {tableSection}
                    {resetPasswordDialog}
                    {unlockDialog}
                </div>
            </div>
        </div>
    );
};

export default UserManagementPage;

