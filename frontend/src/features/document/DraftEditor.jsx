import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { useSubmitDocument, useUpdateDraft } from '@/features/document/documentApi.js'
import DocumentFields from '@/features/document/DocumentFields.jsx'
import SubmitDialog from '@/features/document/SubmitDialog.jsx'
import { useFormTemplate } from '@/features/form/formApi.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import QueryState from '@/shared/ui/QueryState.jsx'

const savedTimeFormat = new Intl.DateTimeFormat('ko-KR', {
  month: 'long',
  day: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
  hourCycle: 'h23',
})

const ALREADY_SUBMITTED_CODES = ['DOCUMENT_NOT_DRAFT', 'DOCUMENT_NOT_REJECTED']

function DraftEditor({ draft, onReload }) {
  const [values, setValues] = useState({
    title: draft.title,
    urgent: draft.urgent,
    workingContent: draft.workingContent,
  })
  const [saved, setSaved] = useState({
    version: draft.version,
    workingSavedAt: draft.workingSavedAt,
  })
  const [changed, setChanged] = useState(false)
  const [saveTried, setSaveTried] = useState(false)
  const [submitTried, setSubmitTried] = useState(false)
  const [confirming, setConfirming] = useState(false)
  const form = useFormTemplate(draft.formId)
  const updateDraft = useUpdateDraft(draft.documentId)
  const submitDocument = useSubmitDocument(draft.documentId, draft.documentStatus)
  const navigate = useNavigate()

  const title = values.title.trim()
  const fields = form.data?.template.fields ?? []
  const emptyFields = fields.filter((field) => field.required && !values.workingContent[field.key]?.trim())
  const submitText = draft.documentStatus === 'REJECTED' ? '재상신' : '상신'
  const pending = updateDraft.isPending || submitDocument.isPending
  const error = submitDocument.error ?? updateDraft.error

  function handleChange(nextValues) {
    setValues(nextValues)
    setChanged(true)
  }

  function save(onSaved) {
    submitDocument.reset()
    updateDraft.mutate(
      { ...values, title, version: saved.version },
      {
        onSuccess: (response) => {
          setValues({ ...values, title })
          setSaved(response)
          setChanged(false)
          onSaved?.(response.version)
        },
      },
    )
  }

  function submit(version) {
    submitDocument.mutate(version, {
      onSuccess: () => navigate(`/documents/${draft.documentId}`, { replace: true }),
    })
  }

  function handleSave() {
    setSaveTried(true)
    if (title === '') {
      return
    }
    save()
  }

  function handleSubmit() {
    setSubmitTried(true)
    if (title === '' || emptyFields.length > 0) {
      return
    }
    setConfirming(true)
  }

  function handleConfirm() {
    setConfirming(false)
    if (changed) {
      save(submit)
      return
    }
    submit(saved.version)
  }

  return (
    <fieldset disabled={pending} className="min-w-0 space-y-4">
      <QueryState query={form} loadingText="양식을 불러오고 있습니다." />

      {form.data && (
        <>
          <DocumentFields fields={fields} values={values} onChange={handleChange} />

          <p className="text-sm text-ink-mut">
            {savedTimeFormat.format(new Date(saved.workingSavedAt))}에 저장됨
          </p>

          {changed && <p className="text-sm">저장하지 않은 내용이 있습니다.</p>}

          {(saveTried || submitTried) && title === '' && <ErrorText>제목을 입력해 주세요.</ErrorText>}

          {submitTried &&
            emptyFields.map((field) => (
              <ErrorText key={field.key}>{field.label} 항목을 입력해 주세요.</ErrorText>
            ))}

          {error && <ErrorText>{error.message}</ErrorText>}

          {error?.status === 0 && (
            <p>이미 {submitDocument.isError ? submitText : '저장'}되었을 수 있습니다.</p>
          )}

          {ALREADY_SUBMITTED_CODES.includes(error?.code) && (
            <Link to={`/documents/${draft.documentId}`} className="inline-block underline">
              문서 보기로 이동
            </Link>
          )}

          {error?.code === 'DOCUMENT_VERSION_CONFLICT' && (
            <div className="space-y-2">
              <p>다시 불러오면 지금 쓴 내용은 사라집니다. 필요하면 먼저 복사해 주세요.</p>
              <button type="button" onClick={onReload} className={buttonsVariant({ intent: 'secondary' })}>
                서버 내용으로 다시 불러오기
              </button>
            </div>
          )}

          <div className="flex flex-wrap gap-2">
            <button type="button" onClick={handleSave} className={buttonsVariant({ intent: 'secondary' })}>
              {updateDraft.isPending ? '저장 중…' : '임시저장'}
            </button>
            <button type="button" onClick={handleSubmit} className={buttonsVariant()}>
              {submitDocument.isPending ? `${submitText} 중…` : submitText}
            </button>
          </div>
        </>
      )}

      {confirming && (
        <SubmitDialog
          documentId={draft.documentId}
          submitText={submitText}
          onSubmit={handleConfirm}
          onClose={() => setConfirming(false)}
        />
      )}
    </fieldset>
  )
}

export default DraftEditor
