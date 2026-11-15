const test = require("node:test");
const assert = require("node:assert/strict");
const {
    DAY_MS,
    readConfig,
    levelFor,
    computeUserReliability,
    computeReviewReliability
} = require("./reliability");

const NOW = Date.UTC(2026, 10, 15);
const config = readConfig();

test("readConfig conserva los valores por defecto e ignora valores inválidos", () => {
    const custom = readConfig({ weight_recency: 1, high_threshold: "80", medium_threshold: -5 });
    assert.equal(custom.weight_recency, 1);
    assert.equal(custom.high_threshold, 70);
    assert.equal(custom.medium_threshold, 40);
});

test("levelFor usa los umbrales de la configuración", () => {
    assert.equal(levelFor(70, config), "alta");
    assert.equal(levelFor(69, config), "media");
    assert.equal(levelFor(40, config), "media");
    assert.equal(levelFor(39, config), "baja");
});

test("usuario sin reseñas ni fecha de cuenta queda con recencia y antigüedad en cero", () => {
    const result = computeUserReliability({ reviews: [], accountCreatedAtMs: null, nowMs: NOW }, config);
    assert.equal(result.recency, 0);
    assert.equal(result.seniority, 0);
    assert.equal(result.approval, 50);
    assert.equal(result.score, 25);
    assert.equal(result.level, "baja");
});

test("usuario antiguo, activo y bien valorado tiene confiabilidad alta", () => {
    const result = computeUserReliability({
        reviews: [{ likes: 18, dislikes: 0, createdAtMs: NOW }],
        accountCreatedAtMs: NOW - 400 * DAY_MS,
        nowMs: NOW
    }, config);
    assert.equal(result.recency, 100);
    assert.equal(result.seniority, 100);
    assert.equal(result.approval, 95);
    assert.equal(result.level, "alta");
});

test("la recencia usa la reseña más nueva y baja con los días", () => {
    const result = computeUserReliability({
        reviews: [
            { likes: 0, dislikes: 0, createdAtMs: NOW - 80 * DAY_MS },
            { likes: 0, dislikes: 0, createdAtMs: NOW - 45 * DAY_MS }
        ],
        accountCreatedAtMs: NOW,
        nowMs: NOW
    }, config);
    assert.equal(result.recency, 50);
});

test("los dislikes bajan la aprobación y el puntaje", () => {
    const base = { accountCreatedAtMs: NOW - 200 * DAY_MS, nowMs: NOW };
    const liked = computeUserReliability({ ...base, reviews: [{ likes: 10, dislikes: 0, createdAtMs: NOW }] }, config);
    const disliked = computeUserReliability({ ...base, reviews: [{ likes: 0, dislikes: 10, createdAtMs: NOW }] }, config);
    assert.ok(disliked.approval < liked.approval);
    assert.ok(disliked.score < liked.score);
});

test("la confiabilidad de la reseña usa sus propios votos y los parámetros del autor", () => {
    const author = { recency: 100, seniority: 100 };
    const good = computeReviewReliability({ likes: 8, dislikes: 0 }, author, config);
    const bad = computeReviewReliability({ likes: 0, dislikes: 8 }, author, config);
    assert.equal(good.score, 95);
    assert.equal(good.level, "alta");
    assert.ok(bad.score < good.score);
});

test("cambiar los pesos cambia el puntaje", () => {
    const input = { reviews: [], accountCreatedAtMs: NOW - 365 * DAY_MS, nowMs: NOW };
    const onlySeniority = readConfig({ weight_recency: 0, weight_seniority: 1, weight_approval: 0 });
    assert.equal(computeUserReliability(input, onlySeniority).score, 100);
});
