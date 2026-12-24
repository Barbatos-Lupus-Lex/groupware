const timeOptions = {
  month: 'long',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
}

const thisYearFormat = new Intl.DateTimeFormat('ko-KR', timeOptions)
const otherYearFormat = new Intl.DateTimeFormat('ko-KR', { year: 'numeric', ...timeOptions })

export function formatDateTime(value) {
  const date = new Date(value)
  const isThisYear = date.getFullYear() === new Date().getFullYear()
  return isThisYear ? thisYearFormat.format(date) : otherYearFormat.format(date)
}
