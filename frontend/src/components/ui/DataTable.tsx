import type { ReactNode } from "react";
import { EmptyState, LoadingState } from "./StateViews";

export interface DataColumn<T> {
  key: string;
  header: string;
  render: (row: T) => ReactNode;
}

interface DataTableProps<T> {
  caption: string;
  columns: DataColumn<T>[];
  rows: T[];
  rowKey: (row: T) => string | number;
  loading?: boolean;
  emptyTitle?: string;
  emptyDescription?: string;
}

export function DataTable<T>({
  caption,
  columns,
  rows,
  rowKey,
  loading = false,
  emptyTitle = "No records found",
  emptyDescription = "Records will appear here once created.",
}: DataTableProps<T>) {
  if (loading) {
    return <LoadingState message={`Loading ${caption.toLowerCase()}...`} />;
  }

  if (rows.length === 0) {
    return <EmptyState title={emptyTitle} description={emptyDescription} />;
  }

  return (
    <>
      <div className="ui-table-wrap ui-table-desktop">
        <table className="ui-table">
          <caption className="skip-link">{caption}</caption>
          <thead>
            <tr>
              {columns.map((col) => (
                <th key={col.key} scope="col">
                  {col.header}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={rowKey(row)}>
                {columns.map((col) => (
                  <td key={col.key}>{col.render(row)}</td>
                ))}
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="ui-table-mobile-cards" aria-label={caption}>
        {rows.map((row) => (
          <div key={rowKey(row)} className="ui-mobile-row-card">
            {columns.map((col) => (
              <div key={col.key} className="ui-mobile-row-item">
                <span className="ui-mobile-row-label">{col.header}</span>
                <div className="ui-mobile-row-value">{col.render(row)}</div>
              </div>
            ))}
          </div>
        ))}
      </div>
    </>
  );
}
