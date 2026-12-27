package com.swapanbhowmik.myblog.acceptance;

import static org.assertj.core.api.Assertions.assertThat;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Titles and names get a random ending, so scenarios never see each other's data and can run against
 * a site that already has posts.
 */
public class BlogSteps {
    private static final String ADMIN_POSTS = "/api/content/admin/posts";
    private static final String ADMIN_COMMENTS = "/api/engagement/admin/comments";
    private static final String ADMIN_MESSAGES = "/api/engagement/admin/messages";

    private record Created(String id, String slug) {}

    private final String mark = UUID.randomUUID().toString().substring(0, 8);
    private final Site visitor = Site.visitor();
    private final Map<String, Created> posts = new HashMap<>();
    private final Map<String, String> originalPages = new HashMap<>();
    private Site owner;
    private Site.Answer answer;

    @Before
    public void signInAsOwner() {
        owner = Site.owner();
    }

    @After
    public void removeWhatTheScenarioMade() {
        posts.values().forEach(p -> owner.send("DELETE", ADMIN_POSTS + "/" + p.id(), null));
        originalPages.forEach((name, body) -> owner.send("PUT", "/api/content/admin/pages/" + name, json("body", body)));
        List<String> mine = owner.get(ADMIN_MESSAGES).read("$[?(@.name == '" + marked("Ada") + "')].id");
        mine.forEach(id -> owner.send("DELETE", ADMIN_MESSAGES + "/" + id, null));
    }

    // Posts

    @Given("a draft titled {string}")
    public void aDraft(String title) {
        write(title, "general", "Some words.");
    }

    @Given("a published post titled {string}")
    public void aPublishedPost(String title) {
        aDraft(title);
        theOwnerPublishes(title);
    }

    @Given("a published post titled {string} with the tag {string}")
    public void aTaggedPost(String title, String tag) {
        write(title, tag + "-" + mark, "Some words.");
        theOwnerPublishes(title);
    }

    @Given("a published post titled {string} that contains {string}")
    public void aPostContaining(String title, String text) {
        write(title, "general", text + " " + mark);
        theOwnerPublishes(title);
    }

    @When("the owner publishes {string}")
    public void theOwnerPublishes(String title) {
        expect(200, owner.send("POST", ADMIN_POSTS + "/" + posts.get(title).id() + "/publish", null));
    }

    @When("the owner unpublishes {string}")
    public void theOwnerUnpublishes(String title) {
        expect(200, owner.send("POST", ADMIN_POSTS + "/" + posts.get(title).id() + "/unpublish", null));
    }

    @When("the owner deletes {string}")
    public void theOwnerDeletes(String title) {
        expect(204, owner.send("DELETE", ADMIN_POSTS + "/" + posts.get(title).id(), null));
    }

    @When("the owner changes the title of {string} to {string}")
    public void theOwnerRenames(String title, String newTitle) {
        expect(200, owner.send("PUT", ADMIN_POSTS + "/" + posts.get(title).id(), postJson(newTitle, "general", "Words.")));
    }

    @Then("visitors can read {string}")
    public void visitorsCanRead(String title) {
        expect(200, visitor.get(address(title)));
        assertThat(slugs("/api/content/posts?size=50&q=" + mark)).contains(posts.get(title).slug());
    }

    @Then("visitors cannot find {string}")
    public void visitorsCannotFind(String title) {
        expect(404, visitor.get(address(title)));
        assertThat(slugs("/api/content/posts?size=50&q=" + mark)).doesNotContain(posts.get(title).slug());
    }

    @Then("visitors see {string} above {string}")
    public void visitorsSeeAbove(String first, String second) {
        assertThat(slugs("/api/content/posts?size=50&q=" + mark))
                .containsExactly(posts.get(first).slug(), posts.get(second).slug());
    }

    @Then("the old address of {string} shows the title {string}")
    public void theOldAddressShows(String title, String newTitle) {
        assertThat(visitor.get(address(title)).<String>read("$.title")).isEqualTo(marked(newTitle));
    }

    @Then("filtering by {string} shows only {string}")
    public void filteringShowsOnly(String tag, String title) {
        assertThat(slugs("/api/content/posts?tag=" + tag + "-" + mark))
                .containsExactly(posts.get(title).slug());
    }

    @Then("searching for {string} shows only {string}")
    public void searchingShowsOnly(String text, String title) {
        assertThat(slugs("/api/content/posts?q=" + Site.encode(text + " " + mark)))
                .containsExactly(posts.get(title).slug());
    }

    @Then("the RSS feed and the sitemap include {string} but not {string}")
    public void theFeedsInclude(String published, String draft) {
        for (var feed : List.of("/feed.xml", "/sitemap.xml")) {
            assertThat(expect(200, visitor.get(feed)).body())
                    .contains("/posts/" + posts.get(published).slug())
                    .doesNotContain("/posts/" + posts.get(draft).slug());
        }
    }

    // Comments and messages

    @When("a visitor comments {string} on {string}")
    public void aVisitorComments(String text, String title) {
        expect(
                202,
                visitor.send(
                        "POST",
                        "/api/engagement/comments",
                        json("postSlug", posts.get(title).slug(), "author", "Ada", "body", text)));
    }

    @When("the owner approves the comment on {string}")
    public void theOwnerApproves(String title) {
        decide(title, "approve");
    }

    @When("the owner rejects the comment on {string}")
    public void theOwnerRejects(String title) {
        decide(title, "reject");
    }

    @Then("visitors see {int} comment(s) on {string}")
    public void visitorsSeeComments(int count, String title) {
        List<String> comments = visitor.get("/api/engagement/comments?postSlug=" + posts.get(title).slug()).read("$[*].id");
        assertThat(comments).hasSize(count);
    }

    @When("a visitor sends the message {string}")
    public void aVisitorSendsAMessage(String text) {
        expect(
                202,
                visitor.send(
                        "POST",
                        "/api/engagement/messages",
                        json("name", marked("Ada"), "email", "ada@example.com", "body", text)));
    }

    @Then("the owner's inbox has the message {string}")
    public void theInboxHas(String text) {
        List<String> bodies = owner.get(ADMIN_MESSAGES).read("$[?(@.name == '" + marked("Ada") + "')].body");
        assertThat(bodies).containsExactly(text);
    }

    // Pages

    @When("the owner changes the {word} page to {string}")
    public void theOwnerChangesThePage(String name, String text) {
        originalPages.putIfAbsent(name, visitor.get("/api/content/pages/" + name).read("$.body"));
        expect(200, owner.send("PUT", "/api/content/admin/pages/" + name, json("body", text)));
    }

    @Then("visitors read {string} on the {word} page")
    public void visitorsReadOnThePage(String text, String name) {
        assertThat(visitor.get("/api/content/pages/" + name).<String>read("$.body")).isEqualTo(text);
    }

    // Access

    @When("a visitor asks for {word}")
    public void aVisitorAsksFor(String path) {
        answer = visitor.get(path);
    }

    @When("someone signs in with the password {string}")
    public void someoneSignsIn(String password) {
        answer = Site.visitor().signIn(password);
    }

    @Then("the site refuses")
    public void theSiteRefuses() {
        expect(401, answer);
    }

    @When("the owner signs out")
    public void theOwnerSignsOut() {
        expect(204, owner.send("POST", "/api/identity/sign-out", null));
    }

    @Then("the owner's browser can no longer open the admin area")
    public void theAdminAreaIsClosed() {
        expect(401, owner.get(ADMIN_POSTS));
        signInAsOwner();
    }

    // Helpers

    private void write(String title, String tag, String body) {
        var created = expect(201, owner.send("POST", ADMIN_POSTS, postJson(title, tag, body)));
        posts.put(title, new Created(created.read("$.id"), created.read("$.slug")));
    }

    private void decide(String title, String action) {
        List<String> waiting =
                owner.get(ADMIN_COMMENTS).read("$[?(@.postSlug == '" + posts.get(title).slug() + "')].id");
        assertThat(waiting).hasSize(1);
        expect(204, owner.send("POST", ADMIN_COMMENTS + "/" + waiting.getFirst() + "/" + action, null));
    }

    private List<String> slugs(String path) {
        return expect(200, visitor.get(path)).read("$.items[*].slug");
    }

    private String address(String title) {
        return "/api/content/posts/" + posts.get(title).slug();
    }

    private String marked(String text) {
        return text + " " + mark;
    }

    private String postJson(String title, String tag, String body) {
        return "{\"title\":\"%s\",\"summary\":\"A summary\",\"body\":\"%s\",\"tags\":[\"%s\"]}"
                .formatted(marked(title), body, tag);
    }

    private static String json(String... namesAndValues) {
        var fields = new HashMap<String, String>();
        for (int i = 0; i < namesAndValues.length; i += 2) {
            fields.put(namesAndValues[i], namesAndValues[i + 1]);
        }
        return com.jayway.jsonpath.Configuration.defaultConfiguration().jsonProvider().toJson(fields);
    }

    private static Site.Answer expect(int status, Site.Answer answer) {
        assertThat(answer.status()).as(answer.body()).isEqualTo(status);
        return answer;
    }
}
