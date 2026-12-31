# Publishing ulpan.games

The website runs as static files behind Nginx on the `dorad-web` EC2 instance
(`il-central-1`), which also hosts other sites. The **Web** workflow publishes it
from `main`, by the same rules as the Google Play and TestFlight jobs: after the
website's own checks pass, unless the commit message holds `[skip distribution]`.

1. The build that passed the tests is packed into a temporary GitHub pre-release.
2. GitHub signs in to AWS through OIDC, with no stored keys.
3. The `ulpan-web-deploy` document makes the server download the release, check the
   SHA-256 of every file, and switch `/var/www/ulpan.games` (a link) to it.
4. If the site does not answer with the new release, the server goes back to the
   previous one. The workflow then checks the public site and removes the
   pre-release.

The server refuses a release that is older than the live one. It keeps the three
newest `web-*` folders in `/var/www/ulpan.games-releases`, and never removes the
`site-*` folders that were uploaded by hand.

To publish again, run the **Web** workflow on `main`. To go back, revert the commit.
In an emergency, point the link on the server at an earlier folder.

The published build sends the events under Play counts in [spec.md](../../spec.md#play-counts).
Its key is the repository secret `GA_WEB_SECRET`, a Measurement Protocol API secret of the
website's stream. Without it the site sends nothing.

## Browser caching

The service worker, `web/public/sw.js`, saves the site for offline play. On every
page opened online it first compares `version.json` with the saved release. When they
differ, it takes each changed file from the site and the rest from the browser, while
the new worker updates the saved copy. A failed update therefore cannot leave a
player on an old release. Files under `/_next/static/` carry a hash in their name.
Those under `/generated/` do not, so the worker always asks the site again before
saving one.

## AWS setup

`aws.yaml` holds the role and the document. After changing it, test the script as
`test_install.sh` describes. Then update the stack with an administrator profile
before merging:

```bash
aws cloudformation deploy --region il-central-1 --stack-name ulpan-web-deploy \
  --template-file web/deploy/aws.yaml --capabilities CAPABILITY_NAMED_IAM
```

The Nginx configuration, `nginx-ulpan.conf`, is not published by the workflow.
Certbot also edits the copy on the server, so change that copy by hand.
