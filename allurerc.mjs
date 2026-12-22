// Presentación del informe. allure-maven lee este archivo al generar target/informe-allure.
import { readFileSync } from "node:fs";

const enActions = process.env.GITHUB_ACTIONS === "true";
const ejecucion = readFileSync(
  new URL("target/test-classes/ejecucion.properties", import.meta.url),
  "utf8",
);
const defectos = ejecucion.match(/^defectos=(.+)$/m)?.[1].trim() || "sin dato";

const copo =
  '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="#2563eb"' +
  ' stroke-width="2" stroke-linecap="round"><path d="M12 2v20M3.3 7l17.4 10M20.7 7L3.3 17' +
  'M9.5 3.5L12 6l2.5-2.5M9.5 20.5L12 18l2.5 2.5"/></svg>';

export default {
  historyLimit: 20,
  variables: {
    Autor: "Fredy Ardila",
    Entorno: enActions ? "GitHub Actions" : "Local",
    Rama: process.env.GITHUB_REF_NAME || "local",
    Sistema: "API y Pagos emulados",
    "Errores del backend": defectos,
    Herramientas: "Java, Playwright, Cucumber",
  },
  categories: {
    rules: [
      {
        name: "Hallazgo A: el backend rechaza 60 días exactos",
        matchers: { statuses: ["failed"], labels: { tag: "hallazgo_A" }, message: /201[^]*422/ },
      },
      {
        name: "Hallazgo B: el backend corre el vencimiento dos veces",
        matchers: { statuses: ["failed"], labels: { tag: "hallazgo_B" }, message: /vencimiento/ },
      },
      {
        name: "Otra regla de negocio que no se cumple",
        matchers: { statuses: ["failed"] },
      },
      {
        name: "Problema de la prueba o del emulador",
        matchers: { statuses: ["broken"] },
      },
    ],
  },
  plugins: {
    awesome: {
      options: {
        logo: `data:image/svg+xml;base64,${Buffer.from(copo).toString("base64")}`,
        reportLanguage: "es",
        theme: "auto",
        groupBy: ["feature"],
        defaultSortBy: "name,asc",
        stepTreeExpansion: "expand_failed_only",
        charts: [
          { type: "currentStatus", title: "Resultado de esta ejecución", metric: "passed" },
          { type: "testResultSeverities", title: "Resultado por severidad" },
          { type: "statusDynamics", title: "Evolución entre ejecuciones", limit: 20 },
          { type: "durations", title: "Duración de las pruebas", groupBy: "none" },
        ],
      },
    },
  },
};
