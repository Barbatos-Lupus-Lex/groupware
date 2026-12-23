import { useState } from 'react'
import { useUpdateDraft } from '@/features/document/documentApi.js'
import DocumentFields from '@/features/document/DocumentFields.jsx'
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
  const form = useFormTemplate(draft.formId)
  const updateDraft = useUpdateDraft(draft.documentId)

  const title = values.title.trim()

  function handleChange(nextValues) {
    setValues(nextValues)
    setChanged(true)
  }

  function handleSave() {
    setSaveTried(true)
    if (title === '') {
      return
    }
    updateDraft.mutate(
      { ...values, title, version: saved.version },
      {
        onSuccess: (response) => {
          setValues({ ...values, title })
          setSaved(response)
          setChanged(false)
        },
      },
    )
  }

  return (
    <fieldset disabled={updateDraft.isPending} className="min-w-0 space-y-4">
      <QueryState query={form} loadingText="양식을 불러오고 있습니다." />

      {form.data && (
        <>
          <DocumentFields fields={form.data.template.fields} values={values} onChange={handleChange} />

          <p className="text-sm text-ink-mut">
            {savedTimeFormat.format(new Date(saved.workingSavedAt))}에 저장됨
          </p>

          {changed && <p className="text-sm">저장하지 않은 내용이 있습니다.</p>}

          {saveTried && title === '' && <ErrorText>제목을 입력해 주세요.</ErrorText>}

          {updateDraft.isError && <ErrorText>{updateDraft.error.message}</ErrorText>}

          {updateDraft.error?.status === 0 && <p>이미 저장되었을 수 있습니다.</p>}

          {updateDraft.error?.code === 'DOCUMENT_VERSION_CONFLICT' && (
            <div className="space-y-2">
              <p>다시 불러오면 지금 쓴 내용은 사라집니다. 필요하면 먼저 복사해 주세요.</p>
              <button type="button" onClick={onReload} className={buttonsVariant({ intent: 'secondary' })}>
                서버 내용으로 다시 불러오기
              </button>
            </div>
          )}

          <button type="button" onClick={handleSave} className={buttonsVariant()}>
            {updateDraft.isPending ? '저장 중…' : '임시저장'}
          </button>
        </>
      )}
    </fieldset>
  )
}

export default DraftEditor
