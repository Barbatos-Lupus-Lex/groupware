function DataTable({ headers, children }) {
  return (
    <div className="overflow-x-auto rounded-md border border-line bg-white">
      <table className="w-full text-left">
        <thead className="border-b border-line bg-surface text-sm whitespace-nowrap text-ink-mut">
        <tr>
          {headers.map((header) => (
            <th key={header} scope="col" className="px-4 py-2 font-normal">
              {header}
            </th>
          ))}
        </tr>
        </thead>
        <tbody className="divide-y divide-line">{children}</tbody>
      </table>
    </div>
  )
}

export default DataTable
