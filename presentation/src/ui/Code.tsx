import { Fragment } from 'react';

const KEYWORDS = new Set(
  'public private protected abstract class interface extends implements return if else for new throw throws try catch final static void double boolean int super this null true false'.split(' '),
);

/** Tiny Java highlighter (no dependency, works offline). */
function highlight(line: string) {
  const out: JSX.Element[] = [];
  const re = /(\/\/.*$)|("[^"]*")|(@\w+)|(\b\d+(?:\.\d+)?\b)|(\b[A-Za-z_]\w*\b)|(\s+)|(.)/g;
  let m: RegExpExecArray | null;
  let k = 0;
  while ((m = re.exec(line))) {
    const [tok, com, str, ann, num, word] = m;
    let cls = '';
    if (com) cls = 'tk-com';
    else if (str) cls = 'tk-str';
    else if (ann) cls = 'tk-ann';
    else if (num) cls = 'tk-num';
    else if (word) cls = KEYWORDS.has(word) ? 'tk-kw' : /^[A-Z]/.test(word) ? 'tk-type' : /^\w+$/.test(word) && line[re.lastIndex] === '(' ? 'tk-fn' : '';
    out.push(cls ? <span key={k++} className={cls}>{tok}</span> : <Fragment key={k++}>{tok}</Fragment>);
  }
  return out;
}

export function Code({ file, src, mark = [] }: { file: string; src: string; mark?: number[] }) {
  const lines = src.replace(/^\n|\n$/g, '').split('\n');
  return (
    <figure className="code">
      <figcaption>{file}</figcaption>
      <pre>
        {lines.map((l, i) => (
          <div key={i} className={mark.includes(i + 1) ? 'code-line mark' : 'code-line'}>
            {highlight(l)}
            {'\n'}
          </div>
        ))}
      </pre>
    </figure>
  );
}
