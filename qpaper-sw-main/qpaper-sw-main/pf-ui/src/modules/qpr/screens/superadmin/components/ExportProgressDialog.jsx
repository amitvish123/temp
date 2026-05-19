import React from 'react';
import { Dialog } from 'primereact/dialog';
import { ProgressBar } from 'primereact/progressbar';

/**
 * Read-only modal shown while an export is in flight. Driven by ProgressTracker
 * snapshots polled from /super-admin/export/progress. Cannot be dismissed —
 * the parent removes it once the stage hits done/failed.
 */
const STAGE_LABELS = {
    not_started: 'Waiting to start…',
    preparing: 'Preparing export',
    'streaming-metadata': 'Writing metadata',
    'streaming-files': 'Streaming files',
    streaming: 'Streaming export data',
    finalizing: 'Finalizing archive',
    done: 'Export complete',
    failed: 'Export failed',
};

const formatBytes = (n) => {
    if (n == null || isNaN(n)) return '—';
    if (n < 1024) return `${n} B`;
    const units = ['KB', 'MB', 'GB', 'TB'];
    let v = n / 1024;
    let i = 0;
    while (v >= 1024 && i < units.length - 1) { v /= 1024; i++; }
    return `${v.toFixed(v >= 100 ? 0 : 1)} ${units[i]}`;
};

const ExportProgressDialog = ({ visible, examLabel, progress }) => {
    const stage = progress?.stage || 'not_started';
    const percent = Math.max(0, Math.min(100, progress?.percent ?? 0));
    const processed = progress?.processedBytes;
    const total = progress?.totalBytes;
    const message = progress?.message;
    const failed = stage === 'failed';

    return (
        <Dialog
            header={`Exporting ${examLabel || 'exam'}`}
            visible={visible}
            onHide={() => { /* not user-dismissible while running */ }}
            closable={false}
            closeOnEscape={false}
            className="super-admin-dialog export-progress-dialog"
            style={{ width: '460px', maxWidth: '95vw' }}
        >
            <div className="dialog-form" style={{ display: 'flex', flexDirection: 'column', gap: '0.75rem' }}>
                <div style={{ fontWeight: 500 }}>{STAGE_LABELS[stage] || stage}</div>
                <ProgressBar
                    value={percent}
                    showValue
                    color={failed ? '#dc2626' : undefined}
                />
                <div style={{ fontSize: '0.85rem', color: '#666' }}>
                    {total > 0
                        ? `${formatBytes(processed)} of ${formatBytes(total)}`
                        : (processed > 0 ? `${formatBytes(processed)} streamed` : 'Estimating size…')}
                </div>
                {message && <div style={{ fontSize: '0.85rem', color: '#666' }}>{message}</div>}
                {failed && (
                    <div style={{ color: '#dc2626', fontSize: '0.85rem' }}>
                        The export did not finish. You can safely retry.
                    </div>
                )}
            </div>
        </Dialog>
    );
};

export default ExportProgressDialog;
