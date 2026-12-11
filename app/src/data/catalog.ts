export type Film = {
  id: string;
  title: string;
  year: number;
  minutes: number;
  genre: string;
  blurb: string;
  video: string;
  poster?: string;
  tone: "meadow" | "snow" | "rain" | "copper";
};

export const films: Film[] = [
  {
    id: "sintel",
    title: "Sintel",
    year: 2010,
    minutes: 15,
    genre: "Fantasía",
    blurb: "Una mujer cruza la nieve buscando al dragón que crió. Corto abierto de la Blender Foundation.",
    video: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
    poster: "/posters/sintel.jpg",
    tone: "snow",
  },
  {
    id: "bunny",
    title: "Big Buck Bunny",
    year: 2008,
    minutes: 10,
    genre: "Comedia",
    blurb: "Un conejo enorme se harta de tres roedores pesados. Comedia abierta, también de Blender.",
    video: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
    tone: "meadow",
  },
  {
    id: "steel",
    title: "Tears of Steel",
    year: 2012,
    minutes: 12,
    genre: "Ciencia ficción",
    blurb: "En una ciudad en ruinas, un grupo intenta cerrar un portal. Ciencia ficción de licencia abierta.",
    video: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
    tone: "rain",
  },
  {
    id: "dream",
    title: "Elephants Dream",
    year: 2006,
    minutes: 11,
    genre: "Surrealismo",
    blurb: "Dos hombres recorren una máquina imposible. El primer corto abierto del proyecto Blender.",
    video: "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
    tone: "copper",
  },
];

export function findFilm(id: string) {
  return films.find((film) => film.id === id);
}
