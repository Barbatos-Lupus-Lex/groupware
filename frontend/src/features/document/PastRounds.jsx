import ApprovalStep from '@/features/document/ApprovalStep.jsx'

function describeResult(lines) {
  const rejectedLine = lines.find((line) => line.approvalLineStatus === 'REJECTED')
  if (!rejectedLine) {
    return '회수'
  }
  return `${rejectedLine.signer.name} 반려 · ${rejectedLine.opinion}`
}

function PastRounds({ rounds }) {
  return (
    <section
      aria-label="지난 회차"
      className="divide-y divide-line rounded-md border border-line bg-white"
    >
      {rounds.map((round) => (
        <details key={round.submissionRound}>
          <summary className="cursor-pointer truncate px-4 py-3">
            <span className="font-semibold">{round.submissionRound}회차</span>
            {` · ${describeResult(round.lines)}`}
          </summary>
          <ol className="divide-y divide-line border-t border-line">
            {round.lines.map((line) => (
              <ApprovalStep key={line.step} line={line} />
            ))}
          </ol>
        </details>
      ))}
    </section>
  )
}

export default PastRounds
