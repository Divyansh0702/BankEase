export function PageHeading({ eyebrow, title, subtitle, actions }) {
  return <header className="page-heading"><div><p className="eyebrow">{eyebrow}</p><h1>{title}</h1>{subtitle && <p className="page-subtitle">{subtitle}</p>}</div>{actions}</header>
}

export function Notice({ kind = 'error', children }) {
  if (!children) return null
  return <div className={`notice ${kind}-notice`} role={kind === 'error' ? 'alert' : 'status'}>{children}</div>
}

export function LoadingState({ children = 'Loading data...' }) {
  return <div className="loading-state" role="status">{children}</div>
}

export function Table({ columns, rows, empty = 'No records to show.' }) {
  return <div className="table-wrap"><table className="data-table"><thead><tr>{columns.map(column => <th key={column.key} className={column.align === 'right' ? 'align-right' : ''}>{column.label}</th>)}</tr></thead><tbody>
    {rows.map((row, index) => <tr key={row.id ?? row.reference ?? row.accountNumber ?? row.email ?? `${index}`}>{columns.map(column => <td key={column.key} className={`${column.align === 'right' ? 'align-right' : ''} ${column.className || ''}`}>{column.render ? column.render(row) : row[column.key] ?? '—'}</td>)}</tr>)}
    {rows.length === 0 && <tr><td colSpan={columns.length}><div className="empty-state">{empty}</div></td></tr>}
  </tbody></table></div>
}

export function FormField({ label, htmlFor, hint, className = '', children }) {
  return <div className={`form-field ${className}`}><label htmlFor={htmlFor}>{label}</label>{children}{hint && <small className="field-hint">{hint}</small>}</div>
}

