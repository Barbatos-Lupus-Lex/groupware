import ErrorText from '@/shared/ui/ErrorText.jsx'
import LabeledField from '@/shared/ui/LabeledField.jsx'

function DocumentFields({ fields, values, onChange }) {
  function changeContent(key, value) {
    onChange({ ...values, workingContent: { ...values.workingContent, [key]: value } })
  }

  return (
    <>
      <LabeledField
        label="제목"
        id="title"
        type="text"
        maxLength={200}
        value={values.title}
        onChange={(event) => onChange({ ...values, title: event.target.value })}
      />

      <label className="flex items-center gap-2">
        <input
          type="checkbox"
          className="size-4"
          checked={values.urgent}
          onChange={(event) => onChange({ ...values, urgent: event.target.checked })}
        />
        긴급
      </label>

      {fields.map((field) => {
        if (field.type !== 'textarea') {
          return <ErrorText key={field.key}>이 양식의 입력 항목을 표시할 수 없습니다.</ErrorText>
        }
        return (
          <LabeledField
            key={field.key}
            label={field.label}
            as="textarea"
            id={`content-${field.key}`}
            rows={12}
            maxLength={field.maxLength}
            value={values.workingContent[field.key] ?? ''}
            onChange={(event) => changeContent(field.key, event.target.value)}
          />
        )
      })}
    </>
  )
}

export default DocumentFields
