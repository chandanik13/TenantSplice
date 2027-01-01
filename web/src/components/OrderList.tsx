import { useEffect, useState } from "react";

import { getOrders } from "../api/orderApi";

import type { Order } from "../api/orderApi";

import type { Tenant } from "../api/tenantApi";


interface OrderListProps {

  tenant: Tenant;

  onClose: () => void;
}


function OrderList({

  tenant,

  onClose

}: OrderListProps) {

  const [orders, setOrders] =
    useState<Order[]>([]);

  const [loading, setLoading] =
    useState(true);

  const [error, setError] =
    useState<string | null>(null);

  const [refreshCount, setRefreshCount] =
    useState(0);


  useEffect(() => {

    const controller = new AbortController();

    async function loadOrders() {

      setLoading(true);

      setError(null);

      setOrders([]);

      try {

        const data = await getOrders(
          tenant.tenantId,
          controller.signal
        );

        if (!controller.signal.aborted) {

          setOrders(data);
        }

      } catch (error) {

        if (!controller.signal.aborted) {

          setError(
            error instanceof Error
              ? error.message
              : "Unable to retrieve orders."
          );
        }

      } finally {

        if (!controller.signal.aborted) {

          setLoading(false);
        }
      }
    }

    void loadOrders();

    return () => controller.abort();

  }, [tenant.tenantId, refreshCount]);


  return (

    <section className="order-section">

      <div className="order-heading">

        <div>

          <p className="order-eyebrow">
            TENANT ORDERS
          </p>

          <h2>{tenant.tenantName}</h2>

          <p className="order-tenant-code">
            Tenant Code: {tenant.tenantCode}
          </p>

        </div>

        <div className="order-actions">

          <button
            type="button"
            onClick={() =>
              setRefreshCount(
                previous => previous + 1
              )
            }
            disabled={loading}
          >
            {loading
              ? "Loading..."
              : "Refresh Orders"}
          </button>

          <button
            type="button"
            className="close-orders"
            onClick={onClose}
          >
            Close
          </button>

        </div>

      </div>


      {loading && (

        <p className="order-message">
          Loading order records...
        </p>

      )}


      {!loading && error && (

        <div
          className="message error"
          role="alert"
        >
          {error}
        </div>

      )}


      {!loading &&
        !error &&
        orders.length === 0 && (

          <p className="order-message">
            No orders found for this tenant.
          </p>

        )}


      {!loading &&
        !error &&
        orders.length > 0 && (

          <>

            <p className="order-count">

              Total orders: {orders.length}

            </p>

            <div className="order-table-wrapper">

              <table className="order-table">

                <thead>

                  <tr>
                    <th>Order Code</th>
                    <th>Status</th>
                    <th>Amount</th>
                  </tr>

                </thead>

                <tbody>

                  {orders.map(order => (

                    <tr key={order.orderId}>

                      <td>

                        <strong>
                          {order.orderCode}
                        </strong>

                      </td>

                      <td>

                        <span
                          className={
                            "order-badge " +
                            order.status.toLowerCase()
                          }
                        >

                          {order.status}

                        </span>

                      </td>

                      <td className="order-amount">

                        ₹{order.amount}

                      </td>

                    </tr>

                  ))}

                </tbody>

              </table>

            </div>

          </>

        )}

    </section>
  );
}

export default OrderList;