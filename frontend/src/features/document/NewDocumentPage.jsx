import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { useCreateDraft } from '@/features/document/documentApi.js'
import DocumentFields from '@/features/document/DocumentFields.jsx'
import { useForms, useFormTemplate } from '@/features/form/formApi.js'
import { cn } from '@/shared/lib/cn.js'
import { buttonsVariant } from '@/shared/ui/buttonsVariant.js'
import ErrorText from '@/shared/ui/ErrorText.jsx'
import LabeledField from '@/shared/ui/LabeledField.jsx'

const EMPTY_VALUES = { title: '', urgent: false, workingContent: { body: '' } }

function NewDocumentPage() {
  const [formId, setFormId] = useState(null)
  const [values, setValues] = useState(EMPTY_VALUES)
  const [saveTried, setSaveTried] = useState(false)
  const forms = useForms()
  const selectedForm = useFormTemplate(formId)
  const createDraft = useCreateDraft()
  const navigate = useNavigate()

  const currentQuery = formId === null ? forms : selectedForm
  const title = values.title.trim()

  function handleSave() {
    setSaveTried(true)
    if (title === '') {
      return
    }
    createDraft.mutate(
      { ...values, title, formId },
      { onSuccess: (created) => navigate(`/documents/${created.documentId}/edit`, { replace: true }) },
    )
  }

  return (
    <section>
      <h1 className="text-2xl font-semibold">새 문서</h1>

      <fieldset disabled={createDraft.isPending} className="mt-6 min-w-0 space-y-4">
        {forms.data?.length === 0 && <p className="text-ink-mut">사용할 수 있는 양식이 없습니다.</p>}

        {forms.data?.length > 0 && (
          <LabeledField
            label="양식"
            as="select"
            id="formId"
            value={formId ?? ''}
            onChange={(event) => setFormId(Number(event.target.value))}
          >
            <option value="" disabled>양식을 고르세요</option>
            {forms.data.map((form) => (
              <option key={form.formId} value={form.formId}>{form.formName}</option>
            ))}
          </LabeledField>
        )}

        {currentQuery.isPending && <p className="text-ink-mut">양식을 불러오고 있습니다.</p>}

        {currentQuery.isLoadingError && (
          <div>
            <ErrorText>{currentQuery.error.message}</ErrorText>
            <button
              type="button"
              onClick={() => currentQuery.refetch()}
              className={cn(buttonsVariant({ intent: 'secondary' }), 'mt-4')}
            >
              다시 시도
            </button>
          </div>
        )}

        {selectedForm.data && (
          <>
            <DocumentFields fields={selectedForm.data.template.fields} values={values} onChange={setValues} />

            {saveTried && title === '' && <ErrorText>제목을 입력해 주세요.</ErrorText>}

            {createDraft.isError && <ErrorText>{createDraft.error.message}</ErrorText>}

            {createDraft.error?.status === 0 && (
              <p>
                이미 저장되었을 수 있습니다. 다시 누르기 전에{' '}
                <Link to="/documents/mine" target="_blank" className="underline">내 문서(새 탭)</Link>
                를 확인해 주세요.
              </p>
            )}

            <button type="button" onClick={handleSave} className={buttonsVariant()}>
              {createDraft.isPending ? '저장 중…' : '임시저장'}
            </button>
          </>
        )}
      </fieldset>
    </section>
  )
}

export default NewDocumentPage
