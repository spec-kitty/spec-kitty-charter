import ai.speckitty.charter.client.ApiClient;
import ai.speckitty.charter.client.ApiException;
import ai.speckitty.charter.client.ApiResponse;
import ai.speckitty.charter.client.ProblemDetails;
import ai.speckitty.charter.client.api.ActivationApi;
import ai.speckitty.charter.client.api.OfferingApi;
import ai.speckitty.charter.client.api.ServiceApi;
import ai.speckitty.charter.client.model.ActivationConfig;
import ai.speckitty.charter.client.model.PackPin;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;

/** Exercises client-java (main) against a locally started charter service, with no Core involved. */
public final class Probe {
    static int pass, total;

    static void probe(String name, Callable<Object> call, String expect) {
        String outcome;
        Object detail;
        try {
            detail = call.call();
            outcome = "ok";
        } catch (ApiException e) {
            outcome = "http " + e.getCode();
            detail = ProblemDetails.from(e)
                    .map(p -> "problem status=" + p.getStatus() + " title=" + p.getTitle() + " code=" + p.getCode())
                    .orElse("not a problem: " + e.getMessage());
        } catch (Exception e) {
            outcome = "client-error";
            detail = e.toString();
        }
        total++;
        boolean held = outcome.equals(expect);
        if (held) pass++;
        System.out.println((held ? "PASS" : "FAIL") + " | " + name + " | " + outcome + " (expected " + expect + ") | "
                + String.valueOf(detail).replace('\n', ' ').substring(0, Math.min(400, String.valueOf(detail).length())));
    }

    public static void main(String[] args) throws Exception {
        String base = args[0] + "/api/v1";
        String token = Files.readString(Path.of(args[1])).strip();
        ApiClient c = new ApiClient().setBasePath(base);
        c.setBearerToken(token);
        ServiceApi svc = new ServiceApi(c);
        OfferingApi off = new OfferingApi(c);
        ActivationApi act = new ActivationApi(c);
        probe("getServiceInfo", () -> svc.getServiceInfo().toJson(), "ok");
        ApiResponse<?> info = svc.getServiceInfoWithHttpInfo();
        System.out.println("     headers: Charter-Contract-Version=" + info.getHeaders().get("Charter-Contract-Version")
                + " Charter-Worktree=" + info.getHeaders().get("Charter-Worktree"));
        probe("getOffering", () -> off.getOffering().getPacks().size() + " packs", "ok");
        probe("createActivation unknown pack -> 422", () -> act.createActivation(
                new ActivationConfig().schemaVersion(2).packs(List.of(new PackPin().packId("no-such-pack")))), "http 422");
        String[] id = {"missing"};
        probe("createActivation built-in", () -> {
            var a = act.createActivation(new ActivationConfig().schemaVersion(2).packs(List.of(new PackPin().packId("built-in"))));
            id[0] = a.getActivationId();
            return a.getActivationId() + " " + a.getRevision();
        }, "ok");
        String[] etag = {null};
        probe("getEffectiveActionContext software-dev/specify", () -> {
            var r = act.getEffectiveActionContextWithHttpInfo(id[0], "software-dev", "specify", null, null);
            etag[0] = r.getHeaders().get("ETag").get(0);
            return r.getData().getArtifacts().size() + " artifacts, etag " + etag[0];
        }, "ok");
        // Known gap (generate-a-client.md caveats): the generated client raises the 304 as an ApiException.
        probe("getEffectiveActionContext If-None-Match (known gap: 304 raised)", () -> act.getEffectiveActionContextWithHttpInfo(
                id[0], "software-dev", "specify", etag[0], null).getStatusCode(), "http 304");
        probe("getEffectiveActionContext unknown action -> 404",
                () -> act.getEffectiveActionContext(id[0], "software-dev", "no-such-action", null, null), "http 404");
        probe("getEffectiveStepPrompt", () -> act.getEffectiveStepPrompt(id[0], "software-dev", "specify", null)
                .getPrompt().length() + " chars", "ok");
        probe("getOpenApiDocument", () -> svc.getOpenApiDocument(null).length() + " chars", "ok");
        ApiClient bad = new ApiClient().setBasePath(base);
        bad.setBearerToken("x".repeat(40));
        probe("wrong token -> 401", () -> new ServiceApi(bad).getServiceInfo(), "http 401");
        System.out.println("{\"passed\": " + pass + ", \"total\": " + total + "}");
        System.exit(pass == total ? 0 : 1);
    }
}
