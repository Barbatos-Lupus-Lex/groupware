import ApprovalStep from '@/features/document/ApprovalStep.jsx'

function ApprovalLine({ lines }) {
  return (
    <section className="rounded-md border border-line bg-white">
      <h2 className="rounded-t-md border-b border-line bg-surface px-4 py-2 font-semibold">결재선</h2>
      <ol className="divide-y divide-line">
        {lines.map((line) => (
          <ApprovalStep key={line.step} line={line} />
        ))}
      </ol>
    </section>
  )
}

export default ApprovalLine
