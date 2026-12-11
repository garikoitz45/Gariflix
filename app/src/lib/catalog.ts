export type Episode = {
  id: string;
  number: number;
  title: string;
  synopsis: string;
  durationMin: number;
  video?: string;
};

export type Title = {
  id: string;
  name: string;
  type: "film" | "series";
  year: number;
  rating: number;
  match: number;
  genres: string[];
  tagline: string;
  synopsis: string;
  cast: string[];
  original: boolean;
  kids: boolean;
  poster: string;
  backdrop: string;
  trailer?: string;
  video?: string;
  durationMin?: number;
  seasons?: number;
  episodes?: Episode[];
};

/* ---------- Arte generado (SVG inline, sin imágenes externas) ---------- */

function wrap(name: string, max: number): string[] {
  const lines: string[] = [];
  let cur = "";
  for (const w of name.split(" ")) {
    if ((cur + " " + w).trim().length > max && cur) {
      lines.push(cur);
      cur = w;
    } else cur = (cur + " " + w).trim();
  }
  if (cur) lines.push(cur);
  return lines;
}

function art(name: string, hue: number, w: number, h: number, big: boolean): string {
  const max = big ? 22 : 11;
  const size = big ? 64 : 34;
  const lines = wrap(name, max);
  const x = big ? w * 0.08 : w * 0.1;
  const y0 = big ? h * 0.62 : h * 0.68;
  const text = lines
    .map(
      (l, i) =>
        `<text x="${x}" y="${y0 + i * size * 1.1}" font-family="Georgia,serif" font-size="${size}" font-weight="600" fill="#f3eee6" fill-opacity="0.94">${l.replace(/&/g, "&amp;")}</text>`,
    )
    .join("");
  const svg =
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${w} ${h}" preserveAspectRatio="xMidYMid slice">` +
    `<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1">` +
    `<stop offset="0" stop-color="hsl(${hue} 55% 26%)"/><stop offset="1" stop-color="hsl(${(hue + 40) % 360} 60% 9%)"/></linearGradient>` +
    `<radialGradient id="r" cx="0.75" cy="0.2" r="0.7"><stop offset="0" stop-color="hsl(${hue} 70% 55%)" stop-opacity="0.35"/><stop offset="1" stop-color="#000" stop-opacity="0"/></radialGradient></defs>` +
    `<rect width="${w}" height="${h}" fill="url(#g)"/><rect width="${w}" height="${h}" fill="url(#r)"/>` +
    `<circle cx="${w * 0.78}" cy="${h * 0.28}" r="${Math.min(w, h) * 0.16}" fill="none" stroke="#f3eee6" stroke-opacity="0.18" stroke-width="2"/>` +
    text +
    `</svg>`;
  return `data:image/svg+xml;utf8,${encodeURIComponent(svg)}`;
}

/* ---------- Vídeos ---------- */

const GSAMPLE = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/";
const IA = "https://archive.org/download/publicmovies212/";
// Fallback si un título no tiene `video`: sustitúyelo por tu propio archivo.
const VIDEOS = [`${GSAMPLE}BigBuckBunny.mp4`];

/* ---------- Datos (títulos reales; solo metadatos) ---------- */

type Seed = Omit<Title, "poster" | "backdrop" | "original" | "episodes"> & {
  hue: number;
  eps?: [string, string, number][];
};

const seeds: Seed[] = [
  {
    id: "nosferatu", name: "Nosferatu", type: "film", year: 1922, rating: 12, match: 95, hue: 150,
    genres: ["Horror","Drama"], kids: false, durationMin: 94,
    video: `${IA}Nosferatu.mp4`,
    tagline: "A symphony of horror.",
    synopsis: "F. W. Murnau’s silent classic. A real-estate clerk travels to Transylvania to close a deal with the strange Count Orlok, and brings something terrible back with him.",
    cast: ["Max Schreck","Gustav von Wangenheim","Greta Schröder"],
  },
  {
    id: "doa", name: "D.O.A.", type: "film", year: 1949, rating: 12, match: 94, hue: 30,
    genres: ["Noir","Crime","Thriller"], kids: false, durationMin: 83,
    video: `${IA}D.O.A._1949.mp4`,
    tagline: "He has been poisoned. He has one night to find out who did it.",
    synopsis: "A man walks into a police station to report a murder: his own. Poisoned with a slow-acting toxin, he has hours left to retrace his steps and find the killer.",
    cast: ["Edmond O’Brien","Pamela Britton","Luther Adler"],
  },
  {
    id: "metropolis", name: "Metropolis", type: "film", year: 1927, rating: 12, match: 92, hue: 215,
    genres: ["Sci-Fi","Drama"], kids: false, durationMin: 153,
    tagline: "The mediator between head and hands must be the heart.",
    synopsis: "Fritz Lang’s towering vision of a divided city: gleaming towers for the elite above, and the workers who keep the machines running far below.",
    cast: ["Brigitte Helm","Gustav Fröhlich","Alfred Abel"],
  },
  {
    id: "m-1931", name: "M", type: "film", year: 1931, rating: 16, match: 93, hue: 355,
    genres: ["Crime","Thriller","Noir"], kids: false, durationMin: 117,
    tagline: "A city hunts a killer. So does the underworld.",
    synopsis: "As police raids disrupt the criminal underworld, the city’s gangsters decide to find a child murderer themselves. Peter Lorre’s breakout role.",
    cast: ["Peter Lorre","Ellen Widmann","Gustaf Gründgens"],
  },
  {
    id: "night-living-dead", name: "Night of the Living Dead", type: "film", year: 1968, rating: 16, match: 90, hue: 0,
    genres: ["Horror","Thriller"], kids: false, durationMin: 96,
    tagline: "They’re coming to get you.",
    synopsis: "Strangers barricade themselves in a rural farmhouse as the recently dead begin to walk. George A. Romero’s low-budget landmark.",
    cast: ["Duane Jones","Judith O’Dea","Karl Hardman"],
  },
  {
    id: "dr-caligari", name: "The Cabinet of Dr. Caligari", type: "film", year: 1920, rating: 12, match: 84, hue: 100,
    genres: ["Horror","Thriller"], kids: false, durationMin: 76,
    tagline: "You must become Caligari.",
    synopsis: "A hypnotist and his sleepwalking attraction arrive at a fair, and a series of murders follows. A cornerstone of German Expressionism.",
    cast: ["Werner Krauss","Conrad Veidt","Lil Dagover"],
  },
  {
    id: "charade", name: "Charade", type: "film", year: 1963, rating: 12, match: 91, hue: 260,
    genres: ["Thriller","Comedy","Mystery"], kids: false, durationMin: 113,
    tagline: "The movie that’s so much fun it’s practically a crime.",
    synopsis: "A recent widow in Paris finds that her husband’s missing fortune is being hunted by men from his past, and the charming stranger helping her may not be who he says.",
    cast: ["Cary Grant","Audrey Hepburn","Walter Matthau"],
  },
  {
    id: "his-girl-friday", name: "His Girl Friday", type: "film", year: 1940, rating: 6, match: 89, hue: 40,
    genres: ["Comedy","Drama"], kids: false, durationMin: 92,
    tagline: "The fastest-talking comedy ever made.",
    synopsis: "A newspaper editor tries to win back his ex-wife and star reporter just before she remarries, using one last big story as bait.",
    cast: ["Cary Grant","Rosalind Russell","Ralph Bellamy"],
  },
  {
    id: "the-general", name: "The General", type: "film", year: 1926, rating: 6, match: 87, hue: 75,
    genres: ["Comedy","Drama"], kids: false, durationMin: 78,
    tagline: "Buster Keaton against an entire war.",
    synopsis: "A railroad engineer chases the Union raiders who have stolen his locomotive, and the woman he loves, across enemy lines.",
    cast: ["Buster Keaton","Marion Mack","Glen Cavender"],
  },
  {
    id: "detour", name: "Detour", type: "film", year: 1945, rating: 12, match: 85, hue: 190,
    genres: ["Noir","Crime","Thriller"], kids: false, durationMin: 68,
    tagline: "Fate, or something like it, took a hand.",
    synopsis: "A down-on-his-luck pianist hitchhiking to Los Angeles takes a ride that becomes a trap of his own telling.",
    cast: ["Tom Neal","Ann Savage","Claudia Drake"],
  },
  {
    id: "the-kid", name: "The Kid", type: "film", year: 1921, rating: 6, match: 88, hue: 15,
    genres: ["Comedy","Drama"], kids: false, durationMin: 68,
    tagline: "A comedy with a smile, and perhaps a tear.",
    synopsis: "Charlie Chaplin’s Tramp finds an abandoned baby and raises him in poverty and joy, until the authorities step in.",
    cast: ["Charles Chaplin","Jackie Coogan","Edna Purviance"],
  },
  {
    id: "big-buck-bunny", name: "Big Buck Bunny", type: "film", year: 2008, rating: 6, match: 90, hue: 120,
    genres: ["Animation","Family","Comedy"], kids: true, durationMin: 10,
    video: `${GSAMPLE}BigBuckBunny.mp4`,
    tagline: "A gentle giant. Three bullies. One very bad idea.",
    synopsis: "Blender Foundation’s open animated short: a large, kind rabbit is pushed too far by three forest rodents.",
    cast: ["Blender Foundation"],
  },
  {
    id: "sintel", name: "Sintel", type: "film", year: 2010, rating: 12, match: 86, hue: 350,
    genres: ["Animation","Fantasy","Drama"], kids: false, durationMin: 15,
    video: `${GSAMPLE}Sintel.mp4`,
    tagline: "A girl. A dragon. A long road.",
    synopsis: "A lone young woman searches for the baby dragon she once befriended, in Blender Foundation’s open fantasy short.",
    cast: ["Halina Reijn","Thom Hoffman"],
  },
  {
    id: "tears-of-steel", name: "Tears of Steel", type: "film", year: 2012, rating: 12, match: 83, hue: 200,
    genres: ["Sci-Fi","Drama"], kids: false, durationMin: 12,
    video: `${GSAMPLE}TearsOfSteel.mp4`,
    tagline: "Some things are worth saving.",
    synopsis: "A group of warriors and scientists try to save the world from destructive robots, in Blender Foundation’s live-action short.",
    cast: ["Derek de Lint","Sergio Hasselbaink","Vanja Rukavina"],
  },
  {
    id: "elephants-dream", name: "Elephants Dream", type: "film", year: 2006, rating: 12, match: 80, hue: 170,
    genres: ["Animation","Sci-Fi"], kids: false, durationMin: 11,
    video: `${GSAMPLE}ElephantsDream.mp4`,
    tagline: "Two characters. One strange machine.",
    synopsis: "Emo and Proog explore an enormous mechanical world. The first open movie from the Blender Foundation.",
    cast: ["Tygo Gernandt","Cas Jansen"],
  },
];

export const CATALOG: Title[] = seeds.map(({ hue, eps, ...t }) => ({
  ...t,
  original: true,
  poster: art(t.name, hue, 400, 600, false),
  backdrop: art(t.name, hue, 1600, 900, true),
  episodes: eps?.map(([title, synopsis, durationMin], i) => ({
    id: `${t.id}-e${i + 1}`,
    number: i + 1,
    title,
    synopsis,
    durationMin,
    video: VIDEOS[0],
  })),
}));

export const FEATURED_IDS = ["nosferatu", "doa", "metropolis"] as const;

const TOP_TEN_IDS = [
  "doa", "nosferatu", "m-1931", "charade", "metropolis",
  "night-living-dead", "big-buck-bunny", "the-kid", "his-girl-friday", "the-general",
];

/* ---------- Consultas ---------- */

export function getTitle(id: string): Title | undefined {
  return CATALOG.find((t) => t.id === id);
}

export function getEpisode(title: Title, episodeId?: string): Episode | undefined {
  if (title.type !== "series" || !title.episodes?.length) return undefined;
  return title.episodes.find((e) => e.id === episodeId) ?? title.episodes[0];
}

export function videoFor(title: Title, episodeId?: string): string {
  return getEpisode(title, episodeId)?.video ?? title.video ?? VIDEOS[0];
}

export function formatDuration(min: number): string {
  if (!min || min < 0) return "0m";
  const h = Math.floor(min / 60);
  const m = Math.round(min % 60);
  return h ? (m ? `${h}h ${m}m` : `${h}h`) : `${m}m`;
}

export const originals = () => CATALOG.filter((t) => t.original);
export const seriesOnly = () => CATALOG.filter((t) => t.type === "series");
export const filmsOnly = () => CATALOG.filter((t) => t.type === "film");
export const kidsSafe = () => CATALOG.filter((t) => t.kids);
export const byGenre = (genre: string) => CATALOG.filter((t) => t.genres.includes(genre));
export const topTen = () =>
  TOP_TEN_IDS.map((id) => getTitle(id)).filter((t): t is Title => t != null);

export function similarTo(title: Title, n: number): Title[] {
  return CATALOG.filter((t) => t.id !== title.id)
    .map((t) => ({ t, score: t.genres.filter((g) => title.genres.includes(g)).length }))
    .sort((a, b) => b.score - a.score || b.t.match - a.t.match)
    .slice(0, n)
    .map((x) => x.t);
}

export function searchCatalog(query: string): Title[] {
  const tokens = query.toLowerCase().split(/\s+/).filter(Boolean);
  if (!tokens.length) return CATALOG;
  return CATALOG.filter((t) => {
    const hay = [t.name, t.tagline, t.type, ...t.genres, ...t.cast].join(" ").toLowerCase();
    return tokens.every((tok) => hay.includes(tok));
  });
}
