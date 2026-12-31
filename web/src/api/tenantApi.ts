export interface Tenant {

  tenantId: string;

  tenantName: string;

  tenantCode: string;

}

export async function getTenants(
  signal?: AbortSignal
): Promise<Tenant[]> {

  const response = await fetch("/v1/tenants", {

    method: "GET",

    headers: {
      Accept: "application/json"
    },

    signal

  });

  if (!response.ok) {

    throw new Error(
      `Unable to load tenants. HTTP ${response.status}`
    );
  }

  const data: unknown = await response.json();

  if (
    !Array.isArray(data) ||
    !data.every(
      tenant =>
        tenant !== null &&
        typeof tenant === "object" &&
        typeof tenant.tenantId === "string" &&
        typeof tenant.tenantName === "string" &&
        typeof tenant.tenantCode === "string"
    )
  ) {

    throw new Error("Invalid tenant response");
  }

  return data;
}