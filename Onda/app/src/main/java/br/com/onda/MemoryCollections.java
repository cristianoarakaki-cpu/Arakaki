package br.com.onda;

import android.app.AlertDialog;
import android.content.Context;
import android.widget.EditText;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

@androidx.media3.common.util.UnstableApi
final class MemoryCollections {
    private final MemoryActivity activity;

    MemoryCollections(MemoryActivity activity) {
        this.activity = activity;
    }

    private JSONArray read() throws JSONException {
        return new JSONArray(activity.getSharedPreferences("memory_collections", Context.MODE_PRIVATE)
                .getString("data", "[]"));
    }

    private void save(JSONArray lists) {
        activity.getSharedPreferences("memory_collections", Context.MODE_PRIVATE).edit()
                .putString("data", lists.toString()).apply();
    }

    void add(MemoryStore.Hit hit) {
        try {
            JSONObject entry = new JSONObject().put("uri", hit.source.uri).put("stamp", hit.source.stamp)
                    .put("kind", hit.source.kind).put("file", hit.source.name).put("note", hit.text)
                    .put("page", hit.page).put("start", hit.start);
            JSONArray lists = read();
            String[] names = names(lists, true);
            new AlertDialog.Builder(activity).setTitle("Guardar na coleção").setItems(names, (d, index) -> {
                if (index == 0) create(entry);
                else append(lists, index - 1, entry);
            }).setNegativeButton("Cancelar", null).show();
        } catch (JSONException error) {
            unavailable();
        }
    }

    private void create(JSONObject entry) {
        EditText name = new EditText(activity);
        name.setSingleLine(true);
        name.setHint("Nome da coleção");
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(80)});
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Nova coleção").setView(name)
                .setPositiveButton("Guardar", null).setNegativeButton("Cancelar", null).show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String label = name.getText().toString().trim();
            if (label.isEmpty()) {
                name.setError("Digite um nome");
                return;
            }
            try {
                JSONArray lists = read();
                lists.put(new JSONObject().put("name", label).put("entries", new JSONArray()));
                append(lists, lists.length() - 1, entry);
                dialog.dismiss();
            } catch (JSONException error) {
                unavailable();
            }
        });
    }

    private void append(JSONArray lists, int index, JSONObject entry) {
        JSONArray entries = lists.optJSONObject(index).optJSONArray("entries");
        for (int i = 0; i < entries.length(); i++) {
            JSONObject saved = entries.optJSONObject(i);
            if (saved.toString().equals(entry.toString())) {
                toast("Este trecho já está na coleção.");
                return;
            }
        }
        entries.put(entry);
        save(lists);
        toast("Trecho guardado na coleção.");
    }

    void show() {
        try {
            JSONArray lists = read();
            if (lists.length() == 0) {
                toast("Abra um resultado da busca e escolha Guardar na coleção.");
                return;
            }
            new AlertDialog.Builder(activity).setTitle("Coleções da memória")
                    .setItems(names(lists, false), (d, i) -> showEntries(lists, i))
                    .setNegativeButton("Fechar", null).show();
        } catch (JSONException error) {
            unavailable();
        }
    }

    private void showEntries(JSONArray lists, int index) {
        JSONObject list = lists.optJSONObject(index);
        JSONArray entries = list.optJSONArray("entries");
        String[] labels = new String[entries.length()];
        for (int i = 0; i < labels.length; i++) {
            JSONObject entry = entries.optJSONObject(i);
            String location = entry.optInt("page") >= 0 ? "Página " + (entry.optInt("page") + 1)
                    : ChapterEdits.format(entry.optLong("start"));
            String note = entry.optString("note");
            labels[i] = entry.optString("file") + " • " + location + "\n"
                    + (note.length() > 160 ? note.substring(0, 160) + "…" : note);
        }
        new AlertDialog.Builder(activity).setTitle(list.optString("name")).setItems(labels, (d, i) -> {
            JSONObject entry = entries.optJSONObject(i);
            new AlertDialog.Builder(activity).setTitle(entry.optString("file")).setMessage(entry.optString("note"))
                    .setPositiveButton("Abrir no ponto", (detail, button) -> activity.openSavedMemory(entry))
                    .setNeutralButton("Remover trecho", (detail, button) -> {
                        entries.remove(i);
                        save(lists);
                        showEntries(lists, index);
                    }).setNegativeButton("Voltar", (detail, button) -> showEntries(lists, index)).show();
        }).setNegativeButton("Voltar", (d, w) -> show())
                .setNeutralButton("Excluir coleção", (d, w) -> new AlertDialog.Builder(activity)
                        .setMessage("Excluir esta coleção?")
                        .setPositiveButton("Excluir", (confirm, choice) -> {
                            lists.remove(index);
                            save(lists);
                        }).setNegativeButton("Cancelar", null).show()).show();
    }

    private static String[] names(JSONArray lists, boolean includeNew) {
        int offset = includeNew ? 1 : 0;
        String[] labels = new String[lists.length() + offset];
        if (includeNew) labels[0] = "Nova coleção";
        for (int i = 0; i < lists.length(); i++) labels[i + offset] = lists.optJSONObject(i).optString("name");
        return labels;
    }

    private void unavailable() { toast("Não foi possível ler as coleções."); }

    private void toast(String message) {
        Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
    }
}
