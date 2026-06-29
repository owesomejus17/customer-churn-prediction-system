import { BrowserRouter, Routes, Route } from "react-router-dom";
import Layout from "./components/Layout";
import SinglePrediction from "./pages/SinglePrediction";
import BulkUpload from "./pages/BulkUpload";
import Analytics from "./pages/Analytics";

export default function App() {
  return (
    <BrowserRouter>
      <Layout>
        <Routes>
          <Route path="/" element={<SinglePrediction />} />
          <Route path="/bulk" element={<BulkUpload />} />
          <Route path="/analytics" element={<Analytics />} />
        </Routes>
      </Layout>
    </BrowserRouter>
  );
}
