import { useEffect, useState } from "react";

import { getTenants } from "../api/tenantApi";

import type { Tenant } from "../api/tenantApi";

import OrderList from "./OrderList";


function TenantList() {

  const [tenants, setTenants] =
    useState<Tenant[]>([]);

  const [loading, setLoading] =
    useState<boolean>(true);

  const [error, setError] =
    useState<string | null>(null);

  const [refreshCount, setRefreshCount] =
    useState(0);

  const [selectedTenantId, setSelectedTenantId] =
    useState<string | null>(null);


  const selectedTenant = tenants.find(
    tenant =>
      tenant.tenantId === selectedTenantId
  );


  useEffect(() => {

    const controller = new AbortController();

    async function loadTenants() {

      setLoading(true);

      setError(null);

      try {

        const data = await getTenants(
          controller.signal
        );

        if (!controller.signal.aborted) {

          setTenants(data);

          setSelectedTenantId(current =>
            data.some(
              tenant => tenant.tenantId === current
            )
              ? current
              : null
          );
        }

      } catch {

        if (!controller.signal.aborted) {

          setError(
            "Unable to load tenants. Check your backend."
          );
        }

      } finally {

        if (!controller.signal.aborted) {

          setLoading(false);
        }
      }
    }

    void loadTenants();

    return () => controller.abort();

  }, [refreshCount]);


  return (

    <section className="tenant-section">

      <div className="tenant-heading">

        <div>

          <h2>Registered Tenants</h2>

          <p>
            Organizations available in the database
          </p>

        </div>

        <button
          type="button"
          onClick={() =>
            setRefreshCount(previous => previous + 1)
          }
          disabled={loading}
        >

          {loading
            ? "Loading..."
            : "Refresh Tenants"}

        </button>

      </div>


      {loading && (

        <p className="tenant-message">
          Loading tenant records...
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
        tenants.length === 0 && (

          <p className="tenant-message">
            No tenants found.
          </p>

        )}


      {!loading &&
        !error &&
        tenants.length > 0 && (

          <>

            <p className="tenant-count">

              Total tenants: {tenants.length}

            </p>

            <div className="tenant-grid">

              {tenants.map(tenant => (

                <article

                  className={
                    "tenant-card" +
                    (
                      selectedTenantId === tenant.tenantId
                        ? " selected-tenant"
                        : ""
                    )
                  }

                  key={tenant.tenantId}

                >

                  <div className="tenant-avatar">

                    {tenant.tenantName
                      .charAt(0)
                      .toUpperCase()}

                  </div>

                  <h3>
                    {tenant.tenantName}
                  </h3>

                  <p className="tenant-label">
                    Tenant Code
                  </p>

                  <code className="tenant-id">
                    {tenant.tenantCode}
                  </code>

                  <button

                    type="button"

                    className="view-orders-button"

                    aria-pressed={
                      selectedTenantId === tenant.tenantId
                    }

                    onClick={() =>
                      setSelectedTenantId(
                        tenant.tenantId
                      )
                    }

                  >

                    {selectedTenantId === tenant.tenantId
                      ? "Viewing Orders"
                      : "View Orders"}

                  </button>

                </article>

              ))}

            </div>


            {selectedTenant && (

              <OrderList

                key={selectedTenant.tenantId}

                tenant={selectedTenant}

                onClose={() =>
                  setSelectedTenantId(null)
                }

              />

            )}

          </>

        )}

    </section>
  );
}

export default TenantList;