interface Section {
  title: string;
  first: number;
}

interface Service {
  id: string;
  name: string;
  first: number;
  sections: Section[];
}

interface Page {
  service: Service;
  section: Section;
  text: string;
}

export interface Rite {
  id: string;
  name: string;
  services: Service[];
  pages: Page[];
}

// A section may occupy several consecutive pages. The same heading can
// occur again in another service, so index each service independently.
export function parseSiddur(tsv: string): Rite[] {
  const rites = new Map<string, Rite>();
  for (const line of tsv.trimEnd().split(/\r?\n/)) {
    const fields = line.split("\t");
    if (fields.length !== 6 || fields.some((field) => !field.trim()))
      throw new Error("Invalid siddur page");
    const [id, name, serviceId, serviceName, title, text] = fields;
    let rite = rites.get(id);
    if (!rite) {
      rite = { id, name, services: [], pages: [] };
      rites.set(id, rite);
    }
    const first = rite.pages.length;
    let service = rite.services.at(-1);
    if (service?.id !== serviceId) {
      service = { id: serviceId, name: serviceName, first, sections: [] };
      rite.services.push(service);
    }
    let section = service.sections.at(-1);
    if (section?.title !== title) {
      section = { title, first };
      service.sections.push(section);
    }
    rite.pages.push({ service, section, text: text.replaceAll("\\n", "\n") });
  }
  return Array.from(rites.values());
}

export function openingPage(rite: Rite, amidah: boolean, previous?: Page) {
  if (previous) {
    const service = rite.services.find(
      (item) => item.id === previous.service.id,
    );
    if (service)
      return (
        service.sections.find((s) => s.title === previous.section.title)
          ?.first ?? service.first
      );
  }
  const morning = rite.services.find((item) => item.id === "shacharit");
  if (!morning) return 0;
  if (amidah)
    return (
      morning.sections.find((s) => s.title.startsWith("עמידה"))?.first ??
      morning.first
    );
  return morning.first;
}

// Preserve the brackets themselves and any nested directions.
export function prayerRuns(text: string) {
  const runs: { text: string; note: boolean }[] = [];
  let depth = 0;
  let start = 0;
  for (let i = 0; i < text.length; i++) {
    if (text[i] === "[") {
      if (depth === 0) {
        if (i > start) runs.push({ note: false, text: text.slice(start, i) });
        start = i;
      }
      depth++;
    } else if (text[i] === "]" && depth > 0) {
      depth--;
      if (depth === 0) {
        runs.push({ note: true, text: text.slice(start, i + 1) });
        start = i + 1;
      }
    }
  }
  if (start < text.length)
    runs.push({ note: depth > 0, text: text.slice(start) });
  return runs;
}
