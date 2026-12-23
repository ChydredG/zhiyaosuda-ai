const chapters = new Set(['INGREDIENT', 'INDICATION', 'DIRECTIONS', 'INTERACTIONS', 'ADVERSE',
  'PRECAUTION', 'CONTRAINDICATION', 'STORAGE', 'CART', 'ORDERS', 'ACCOUNT', 'COVERAGE', 'HELP', 'SCOPE'])

export function citation(message) {
  const data = message?.structuredContent
  const ref = data?.citation
  if (message?.role !== 'ASSISTANT' || message.safetyStatus !== 'INFO' ||
      data?.riskLevel !== 'CAUTION' || data.needHumanHandoff !== false ||
      !chapters.has(ref?.section) || !Number.isSafeInteger(ref.revision) || ref.revision <= 0 ||
      ![ref.title, ref.source, ref.text].every(s => typeof s === 'string' && s.trim()) ||
      ref.text.length > 4000 || ref.source.length > 120 || ref.title.length > 150) return null
  return { title: ref.title, source: ref.source, revision: ref.revision, text: ref.text }
}
