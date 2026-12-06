// The species-search feature — the first real dogfood of @raby/ripple. State is signals; the async
// search is a `resource` (from @raby/ripple/resource) that debounces, aborts the previous request and
// exposes its outcome as signals; derived UI text is `computed`; the DOM tracks it all through the
// ripple-dom binding. This feature used to hand-roll that effect (timer, AbortController, a
// stale-response check); resource() is that pattern, extracted and tested in the library.
import { computed, signal } from '@raby/ripple'
import { resource } from '@raby/ripple/resource'
import type { Disposer } from '@raby/ripple'
import { searchSpecies, type SpeciesResponse } from './api'
import { list, on, mountView, show, text } from './dom'
import { el, humanizeStatus } from './util'

const DEBOUNCE_MS = 250

type Status = 'idle' | 'loading' | 'ok' | 'error'

function renderRow(s: SpeciesResponse): HTMLLIElement {
  const en = s.commonNames.find((c) => c.language === 'en')?.name ?? s.scientificName
  const badge = el('span', { class: `badge badge--${s.conservationStatus}` }, humanizeStatus(s.conservationStatus))
  const header = el('div', { class: 'result__head' }, el('span', { class: 'result__name' }, en), badge)
  const sci = el('em', { class: 'result__sci' }, s.scientificName)
  const taxo = el(
    'div',
    { class: 'result__taxo' },
    `${s.taxonomy.order} · ${s.taxonomy.family} · ${s.taxonomy.genus}`,
  )
  return el('li', { class: 'result' }, header, sci, taxo)
}

/** Build the species-search UI into `root` and wire it to ripple. Returns a disposer that stops
 *  every binding and the search (aborting a request in flight) and removes the DOM. */
export function mountSpeciesSearch(root: HTMLElement): Disposer {
  return mountView(() => {
    const query = signal('')
    const trimmed = computed(() => query().trim())

    // The debounced, abortable search, as one resource: it refetches when the trimmed query changes
    // (fewer than 2 characters fetches nothing), aborts a superseded request, ignores a late answer,
    // and is disposed with the view. The API reports a rejected query as a value ({ ok: false }); a
    // transport failure rejects and lands in `search.error()`.
    const search = resource(
      () => {
        const q = trimmed()
        return q.length < 2 ? undefined : q
      },
      (q, abort) => searchSpecies(q, 20, abort),
      { debounce: DEBOUNCE_MS, name: 'species search' },
    )

    const status = computed<Status>(() => {
      if (search.loading()) return 'loading'
      if (search.error() !== undefined) return 'error'
      const r = search.value()
      if (r === undefined) return 'idle'
      return r.ok ? 'ok' : 'error'
    })
    const results = computed<readonly SpeciesResponse[]>(() => {
      const r = search.value()
      return status() === 'ok' && r?.ok ? r.species : []
    })
    const errorMsg = computed(() => {
      const err = search.error()
      if (err !== undefined) return err instanceof Error ? err.message : 'Search request failed'
      const r = search.value()
      return r && !r.ok ? r.error.message : ''
    })

    const statusText = computed(() => {
      switch (status()) {
        case 'loading':
          return 'Searching…'
        case 'error':
          return errorMsg()
        case 'ok': {
          const n = results().length
          return n === 0 ? `No species match “${trimmed()}”` : `${String(n)} result${n === 1 ? '' : 's'}`
        }
        default:
          return trimmed().length === 1 ? 'Type at least 2 characters to search' : ''
      }
    })

    const input = el('input', {
      id: 'species-q',
      type: 'search',
      autocomplete: 'off',
      placeholder: 'Try “robin”, “falcon”, “merula”…',
    })
    const label = el('label', { for: 'species-q' }, 'Search species')
    const form = el('form', { class: 'search', role: 'search' }, label, input)
    const statusLine = el('p', { class: 'status', role: 'status', 'aria-live': 'polite' })
    const resultsList = el('ul', { class: 'results', 'aria-label': 'Species results' })
    const main = el(
      'main',
      { class: 'app' },
      el(
        'header',
        {},
        el('h2', {}, 'Find a species'),
        el('p', { class: 'tagline' }, 'Fuzzy search over the taxonomy read model.'),
      ),
      form,
      statusLine,
      resultsList,
    )
    root.append(main)

    on(form, 'submit', (e) => e.preventDefault())
    on(input, 'input', () => query(input.value))
    text(statusLine, statusText)
    show(resultsList, () => status() === 'ok' && results().length > 0)
    list(resultsList, results, { key: (sp) => sp.id, render: renderRow })

    return main
  })
}
