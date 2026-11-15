/**
 * Cálculo de confiabilidad de usuarios y reseñas (adicional 13).
 *
 * Este módulo no usa Firestore: recibe los datos ya leídos y devuelve los valores a guardar, así
 * se puede probar con node --test. index.js lee los datos, llama estas funciones y escribe el
 * resultado en users/{userId} y reviews/{reviewId}.
 *
 * Parámetros (de 0 a 1):
 * - recency: qué tan reciente es la última reseña activa; baja hasta 0 en recency_window_days.
 * - seniority: antigüedad de la cuenta; llega a 1 en seniority_full_days.
 * - approval: likes / (likes + dislikes) de las reseñas, suavizado con approval_prior_votes votos
 *   neutros para que una sola reacción no mueva todo el puntaje.
 */

const DAY_MS = 24 * 60 * 60 * 1000;
const VERIFIED_BONUS_POINTS = 10;

/** Valores que se usan si config/reliability no existe o le falta algún campo. */
const DEFAULT_CONFIG = Object.freeze({
    weight_recency: 0.3,
    weight_seniority: 0.2,
    weight_approval: 0.5,
    recency_window_days: 90,
    seniority_full_days: 365,
    approval_prior_votes: 2,
    high_threshold: 70,
    medium_threshold: 40
});

/**
 * Mezcla config/reliability con los valores por defecto e ignora campos que no sean números válidos.
 *
 * @param {object|undefined} data Datos del documento config/reliability.
 * @returns {object} Configuración completa.
 */
function readConfig(data) {
    const config = { ...DEFAULT_CONFIG };
    if (!data) return config;
    for (const key of Object.keys(DEFAULT_CONFIG)) {
        const value = data[key];
        if (typeof value === "number" && Number.isFinite(value) && value >= 0) {
            config[key] = value;
        }
    }
    return config;
}

/** Nivel guardado en Firestore; la app lo lee con ReliabilityLevel.fromStored. */
function levelFor(score, config) {
    if (score >= config.high_threshold) return "alta";
    if (score >= config.medium_threshold) return "media";
    return "baja";
}

function clamp01(value) {
    return Math.min(1, Math.max(0, value));
}

function toPercent(value) {
    return Math.round(clamp01(value) * 100);
}

function approvalOf(likes, dislikes, config) {
    const prior = config.approval_prior_votes;
    const total = likes + dislikes + prior;
    // Sin votos ni votos previos, la aprobación queda neutra.
    if (total === 0) return 0.5;
    return (likes + prior * 0.5) / total;
}

function weightedScore(recency, seniority, approval, config) {
    const weights = config.weight_recency + config.weight_seniority + config.weight_approval;
    if (weights === 0) return 0;
    const score = (
        recency * config.weight_recency +
        seniority * config.weight_seniority +
        approval * config.weight_approval
    ) / weights;
    return toPercent(score);
}

/**
 * Calcula la confiabilidad de un usuario.
 *
 * @param {object} input
 * @param {Array<{likes:number, dislikes:number, createdAtMs:(number|null)}>} input.reviews Reseñas activas.
 * @param {number|null} input.accountCreatedAtMs Fecha de creación de la cuenta.
 * @param {number} input.nowMs Momento del cálculo.
 * @param {boolean} input.isVerified Indica si el correo del autor está verificado.
 * @param {object} config Resultado de readConfig.
 * @returns {{score:number, level:string, recency:number, seniority:number, approval:number}}
 *   recency, seniority y approval van de 0 a 100, igual que score.
 */
function computeUserReliability({ reviews, accountCreatedAtMs, nowMs, isVerified, isAdmin }, config) {
    const lastReviewMs = reviews.reduce(
        (latest, review) => review.createdAtMs != null && review.createdAtMs > latest
            ? review.createdAtMs
            : latest,
        -Infinity
    );
    const recency = lastReviewMs === -Infinity || config.recency_window_days === 0
        ? 0
        : clamp01(1 - (nowMs - lastReviewMs) / (config.recency_window_days * DAY_MS));

    const seniority = accountCreatedAtMs == null
        ? 0
        : config.seniority_full_days === 0
            ? 1
            : clamp01((nowMs - accountCreatedAtMs) / (config.seniority_full_days * DAY_MS));

    const likes = reviews.reduce((sum, review) => sum + Math.max(0, review.likes || 0), 0);
    const dislikes = reviews.reduce((sum, review) => sum + Math.max(0, review.dislikes || 0), 0);
    const approval = approvalOf(likes, dislikes, config);

    const score = isAdmin === true ? 100 : Math.min(
        100,
        weightedScore(recency, seniority, approval, config) +
            (isVerified === true ? VERIFIED_BONUS_POINTS : 0)
    );
    return {
        score,
        level: levelFor(score, config),
        recency: toPercent(recency),
        seniority: toPercent(seniority),
        approval: toPercent(approval)
    };
}

/**
 * Calcula la confiabilidad de una reseña: usa la aprobación de la propia reseña y la recencia y
 * antigüedad de su autor, con los mismos pesos.
 *
 * @param {{likes:number, dislikes:number}} review Votos de la reseña.
 * @param {{recency:number, seniority:number}} author Resultado de computeUserReliability.
 * @param {object} config Resultado de readConfig.
 * @param {boolean} isVerified Indica si el correo del autor está verificado.
 * @returns {{score:number, level:string}}
 */
function computeReviewReliability(review, author, config, isVerified = false) {
    const approval = approvalOf(
        Math.max(0, review.likes || 0),
        Math.max(0, review.dislikes || 0),
        config
    );
    const score = Math.min(
        100,
        weightedScore(author.recency / 100, author.seniority / 100, approval, config) +
            (isVerified === true ? VERIFIED_BONUS_POINTS : 0)
    );
    return { score, level: levelFor(score, config) };
}

module.exports = {
    DAY_MS,
    DEFAULT_CONFIG,
    readConfig,
    levelFor,
    computeUserReliability,
    computeReviewReliability
};
