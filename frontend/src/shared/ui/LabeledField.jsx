function LabeledField({ label, as: Control = 'input', id, ...controlProps }) {
  return (
    <div>
      <label htmlFor={id} className="block text-sm text-ink-mut">
        {label}
      </label>
      <Control
        {...controlProps}
        id={id}
        className="mt-1 block w-full rounded-md border border-line-strong bg-white px-3 py-2 text-base"
      />
    </div>
  )
}

export default LabeledField
