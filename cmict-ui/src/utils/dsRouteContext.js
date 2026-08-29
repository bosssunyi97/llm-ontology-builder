const STORAGE_KEY = "ontology.dsRouteContext";

export function saveDsRouteContext(ctx) {
  if (!ctx || ctx.dsId == null || ctx.dsId === "") {
    return;
  }
  try {
    sessionStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        dsId: String(ctx.dsId),
        dsName: ctx.dsName || ""
      })
    );
  } catch (e) {
    // ignore quota / private mode
  }
}

export function readDsRouteContext() {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : {};
  } catch (e) {
    return {};
  }
}

/**
 * Prefer hidden route params, then session, then legacy query.
 * Strips dsId/dsName from the address bar when they leak in.
 */
export function resolveDsRouteContext(vm) {
  const route = vm.$route || {};
  const params = route.params || {};
  const query = route.query || {};
  const stored = readDsRouteContext();
  const dsId = params.dsId || stored.dsId || query.dsId || "";
  const dsName = params.dsName || stored.dsName || query.dsName || "";
  if (dsId) {
    saveDsRouteContext({ dsId, dsName });
  }
  if (query.dsId || query.dsName) {
    const nextQuery = { ...query };
    delete nextQuery.dsId;
    delete nextQuery.dsName;
    vm.$router.replace({ path: route.path, query: nextQuery }).catch(() => {});
  }
  return { dsId, dsName };
}

export function goScanPage(router, { dsId, dsName }) {
  saveDsRouteContext({ dsId, dsName });
  return router.push({
    name: "DataSourceScan",
    params: { dsId: String(dsId), dsName: dsName || "" }
  });
}

export function goOntologyPage(router, path, { dsId, dsName }) {
  saveDsRouteContext({ dsId, dsName });
  return router.push({ path });
}
