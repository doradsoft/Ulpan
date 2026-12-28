import { JsonLd } from "@/components/JsonLd";
import { pageMetadata, siteJsonLd } from "@/core/seo";
import {
  getServerCatalog,
  getServerCreditsData,
  getServerHebrewLabels,
  getServerPicturesUnion,
  getServerPrivacySections,
  getServerVectorLogoStems,
  getSiteDescription,
} from "@/core/serverData";
import { HomeClient } from "./HomeClient";

export function generateMetadata() {
  return {
    ...pageMetadata({
      title: "אולפן: משחקי למידה בעברית לילדים",
      absoluteTitle: true,
      description: getSiteDescription(),
      path: "/",
    }),
    // Google Search Console rechecks this tag, so removing it ends access to the search reports.
    verification: { google: "MV_DRDRqTOgdJAqBc-N1ZvxPq4rCWJt1Qrl6QqjMu6g" },
  };
}

export default function HomePage() {
  const catalog = getServerCatalog();
  const hebrewLabels = getServerHebrewLabels();
  const picturesUnion = getServerPicturesUnion();
  const vectorStems = getServerVectorLogoStems();
  const creditsSections = getServerCreditsData();
  const privacySections = getServerPrivacySections();

  return (
    <>
      <JsonLd data={siteJsonLd(getSiteDescription())} />
      <HomeClient
        catalog={catalog}
        hebrewLabels={hebrewLabels}
        picturesUnion={picturesUnion}
        vectorStems={vectorStems}
        creditsSections={creditsSections}
        privacySections={privacySections}
      />
    </>
  );
}
