export interface Order {

  tenantId: string;

  orderId: string;

  orderCode: string;

  status: string;

  amount: string;
}


// Validate the response received from the backend

function isOrder(value: unknown): value is Order {

  if (
    typeof value !== "object" ||
    value === null
  ) {
    return false;
  }

  const row = value as Partial<Order>;

  return (
    typeof row.tenantId === "string" &&
    typeof row.orderId === "string" &&
    typeof row.orderCode === "string" &&
    typeof row.status === "string" &&
    typeof row.amount === "string" &&
    /^\d+\.\d{2}$/.test(row.amount)
  );
}


// Retrieve orders for the selected tenant

export async function getOrders(

  tenantId: string,

  signal: AbortSignal

): Promise<Order[]> {

  const url =
    "/v1/tenants/" +
    encodeURIComponent(tenantId) +
    "/orders";

  const response = await fetch(url, {

    signal,

    cache: "no-store"

  });

  if (response.status === 404) {

    throw new Error("Tenant not found.");
  }

  if (!response.ok) {

    throw new Error(
      "Order request failed (HTTP " +
      response.status +
      ")."
    );
  }

  const data: unknown = await response.json();

  if (
    !Array.isArray(data) ||
    !data.every(isOrder)
  ) {

    throw new Error("Invalid order response.");
  }

  if (
    data.some(
      order => order.tenantId !== tenantId
    )
  ) {

    throw new Error(
      "Received orders for a different tenant."
    );
  }

  return data;
}