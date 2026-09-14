import { renderMarkdown } from '@/utils/markdown'

describe('AI markdown renderer', () => {
  it('renders emphasis and lists with safe HTML', () => {
    const html = renderMarkdown('**重点**\n\n- 第一项\n- 第二项\n\n<script>alert(1)</script>')

    expect(html).toContain('<strong>重点</strong>')
    expect(html).toContain('<ul>')
    expect(html).toContain('<li>第一项</li>')
    expect(html).not.toContain('<script>')
  })
})
