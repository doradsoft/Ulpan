import {
  getServerCatalog,
  getServerCreditsData,
  getServerHebrewLabels,
  getServerPicturesUnion,
  getServerPrivacySections,
  getServerVectorLogoStems,
} from "@/core/serverData";
import { HomeClient } from "./HomeClient";

export default function HomePage() {
  const catalog = getServerCatalog();
  const hebrewLabels = getServerHebrewLabels();
  const picturesUnion = getServerPicturesUnion();
  const vectorStems = getServerVectorLogoStems();
  const creditsSections = getServerCreditsData();
  const privacySections = getServerPrivacySections();

  return (
    <HomeClient
      catalog={catalog}
      hebrewLabels={hebrewLabels}
      picturesUnion={picturesUnion}
      vectorStems={vectorStems}
      creditsSections={creditsSections}
      privacySections={privacySections}
    />
  );
}
