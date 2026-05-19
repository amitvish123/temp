import React from 'react';
import { DataTable } from 'primereact/datatable';
import { Column } from 'primereact/column';
import { InputText } from 'primereact/inputtext';

/**
 * Common card + configurable DataTable for the Super Admin console.
 * Both Exam Details and Subject Configuration use this component —
 * only the data and column definitions differ.
 */
const ConsoleCardTable = ({
    cardClassName = '',
    tableClassName = '',
    title,
    titleSuffix = '',
    searchValue = '',
    onSearchChange,
    searchPlaceholder = 'Search...',
    toolbar,
    columns = [],
    value = [],
    dataKey = 'id',
    loading = false,
    emptyMessage = 'No data.',
    emptyContent,
    onRowClick,
    rowClassName,
    sortMode = 'multiple',
    removableSort = true,
    paginator = false,
    rows,
    first,
    onPage,
    rowsPerPageOptions,
    paginatorTemplate,
}) => {
    const showSearch = onSearchChange != null;
    const showTable = emptyContent == null;
    const hasToolbar = showSearch || !!toolbar;

    return (
        <section className={`console-section-card ${cardClassName}`.trim()} aria-label={title}>
            <div className="section-header">
                <h2 className="section-title">
                    {title}
                    {titleSuffix ? ` ${titleSuffix}` : ''}
                </h2>
                {hasToolbar && (
                    <div className="section-toolbar">
                        {showSearch && (
                            <div className="search-wrap">
                                <i className="pi pi-search search-icon" aria-hidden />
                                <InputText
                                    value={searchValue}
                                    onChange={(e) => onSearchChange(e.target.value)}
                                    placeholder={searchPlaceholder}
                                    className="search-input"
                                    aria-label={searchPlaceholder}
                                />
                            </div>
                        )}
                        {toolbar}
                    </div>
                )}
            </div>
            <div className={`section-table-wrap${!showTable ? ' section-table-wrap--empty' : ''}`}>
                {emptyContent}
                {showTable && (
                    <DataTable
                        value={value}
                        dataKey={dataKey}
                        className={`console-datatable ${tableClassName}`.trim()}
                        loading={loading}
                        emptyMessage={emptyMessage}
                        onRowClick={onRowClick}
                        rowClassName={rowClassName}
                        sortMode={sortMode}
                        removableSort={removableSort}
                        scrollable
                        scrollHeight="flex"
                        paginator={paginator}
                        rows={rows}
                        first={first}
                        onPage={onPage}
                        rowsPerPageOptions={rowsPerPageOptions}
                        paginatorTemplate={paginatorTemplate}
                    >
                        {columns.map((col, idx) => (
                            <Column
                                key={col.field || col.header || idx}
                                field={col.field}
                                header={col.header}
                                style={col.style}
                                sortable={col.sortable !== false}
                                body={col.body}
                                sortField={col.sortField}
                                className={col.className}
                                headerClassName={col.headerClassName ?? col.className}
                            />
                        ))}
                    </DataTable>
                )}
            </div>
        </section>
    );
};

export default ConsoleCardTable;
