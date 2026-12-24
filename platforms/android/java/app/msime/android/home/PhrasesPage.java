package app.msime.android.home;

import app.msime.android.UiText;
import app.msime.android.DimensionPolicy;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.Nullable;
import app.msime.android.CommonPhrasesStore;
import app.msime.android.CommunityRequest;
import app.msime.android.ImageViewPolicy;
import app.msime.android.LayoutPolicy;
import app.msime.android.ThemeColorPolicy;
import app.msime.android.ViewPolicy;

/**
 * 常用语页：管理分类、默认展开项以及每条常用语的正文、备注和归属。
 *
 * <p>读写全部经 {@link CommonPhrasesStore}，键盘的「常用语」面板读的是同一份，所以这里改完键盘下次打开面板就能看到。修改经 {@link CommonPhrasesStore#replace}，条目仍属于原来的来源（自己添加的或某个短语包）。
 */
public final class PhrasesPage extends ReloadingDetailPage {
    @Nullable private CommonPhrasesStore.Document document;

    @Override protected void onContentReady() {
        if (document != null) render(document);
    }

    @Override protected void reload() {
        HostTask.run(this, CommonPhrasesStore::load, this::apply);
    }

    private void apply(@Nullable CommonPhrasesStore.Result result) {
        if (result == null) {
            MsToast.show(requireContext(), CommonPhrasesStore.failureMessage(""));
            return;
        }
        if (!result.ok()) {
            MsToast.show(requireContext(), result.failure());
            return;
        }
        document = result.document();
        render(document);
    }

    private void render(CommonPhrasesStore.Document current) {
        LinearLayout target = contentColumn();
        if (target == null) return;
        target.removeAllViews();
        GroupCard categories = GroupCard.add(target, "分类（" + current.categories().size() + "/6）");
        categories.nav(UiText.label("默认展开"), null, current.expandedCategory().isEmpty()
            ? "不展开" : current.categoryName(current.expandedCategory()), this::chooseExpandedCategory).help(UiText.label("每次打开键盘常用语面板时使用"));
        for (CommonPhrasesStore.Category category : current.categories()) {
            GroupCard.Row row = categories.nav(category.name(), null, "管理", () -> manageCategory(category));
            row.view().setContentDescription("管理常用语分类 " + category.name());
        }
        categories.button(UiText.label("添加分类"), null, "新建", () -> editCategory(null)).help(UiText.label("最多 6 个分类，名称最多 20 字"));
        GroupCard list = GroupCard.add(target, UiText.label("常用语")).help(UiText.label("在键盘「常用语」面板中，点一下即可发送。"));
        if (current.phrases().isEmpty()) {
            list.note(UiText.label("还没有常用语。添加以后，在键盘的「常用语」面板里点一下就能发送。"));
        } else {
            // 长按一条拖动排序（整条含分类行一起浮起、其余让位、贴边自动滚动，拖动由 ReorderList 管）；松手把新位次经 CommonPhrasesStore.move 落盘，键盘面板读同一份列表、按同一顺序显示。排序是全列表顺序，分类内相对顺序随之而变。
            ReorderList<CommonPhrasesStore.Phrase> reorder = new ReorderList<>(requireContext(),
                current.phrases(), (phrase, index) -> phraseRow(current, phrase),
                (from, to) -> movePhrase(current.phrases().get(from), to));
            list.addView(reorder.view());
            list.help(UiText.label("点一条常用语可以修改，长按拖动排序。"));
        }
        GroupCard add = GroupCard.add(target, null);
        add.button(UiText.label("添加常用语"), null, "添加", this::showAddDialog);
        // 社区短语包装进来就在这一页里；浏览和添加在社区短语的完整列表里，表达页的「发现短语」也通向那里。
        add.nav(UiText.label("浏览社区短语包"), null, null,
            () -> CommunityFragment.browse(requireContext(), CommunityRequest.Kind.PHRASE)).help(UiText.label("别人分享的短语包，添加后出现在这里"));
    }

    /**
     * 一条常用语的整块：正文行（正文、备注、删除）加分类行（有分类时），与原来两行 GroupCard 的样子一致。正文行点按修改、长按拖动排序；删除按钮和分类行自己响应，不会连带修改或拖动。
     */
    private ReorderList.Row phraseRow(CommonPhrasesStore.Document current, CommonPhrasesStore.Phrase phrase) {
        Context context = requireContext();
        LinearLayout block = LayoutPolicy.column(context);
        LinearLayout line = LayoutPolicy.row(context);
        ViewPolicy.setCenteredVertically(line);
        ViewPolicy.setRowMinimumHeight(context, line);
        ViewPolicy.setRowPadding(context, line);
        LinearLayout texts = LayoutPolicy.column(context);
        TextView title = ViewPolicy.styledLabel(context, phrase.text(), Ui.TEXT_ROW_TITLE, 400,
            ThemeColorPolicy.text(context));
        texts.addView(title, LayoutPolicy.wrapParams());
        if (!phrase.note().isEmpty()) {
            TextView note = ViewPolicy.styledLabel(context, "备注：" + phrase.note(),
                Ui.TEXT_ROW_SUBTITLE, 400, ThemeColorPolicy.subText(context));
            ViewPolicy.setMaxLinesEllipsized(note, 2);
            LinearLayout.LayoutParams noteParams = LayoutPolicy.wrapParams();
            noteParams.topMargin = DimensionPolicy.pixels(context, 1);
            texts.addView(note, noteParams);
        }
        line.addView(texts, LayoutPolicy.weightedWrapParams(1f));
        TextView delete = HomeButtonPolicy.tonalButton(context, "删除", "删除，" + phrase.text(), 500,
            () -> remove(phrase));
        line.addView(delete, LayoutPolicy.rowGapParams(context, Ui.ROW_GAP));
        // 点整行修改这一条（#5673）；行尾的「删除」按钮自己响应，不会连带打开修改框。长按同一行拖动排序，由 ReorderList 接管。
        ViewPolicy.makeClickable(line, context, () -> showEditDialog(phrase));
        block.addView(line, LayoutPolicy.matchWidthWrapParams());
        if (!current.categories().isEmpty()) {
            LinearLayout category = LayoutPolicy.row(context);
            ViewPolicy.setCenteredVertically(category);
            ViewPolicy.setRowMinimumHeight(context, category);
            ViewPolicy.setRowPadding(context, category);
            TextView label = ViewPolicy.styledLabel(context, UiText.label("分类"), Ui.TEXT_ROW_TITLE, 400,
                ThemeColorPolicy.text(context));
            category.addView(label, LayoutPolicy.weightedWrapParams(1f));
            TextView value = ViewPolicy.trailingValue(context, current.categoryName(phrase.category()),
                Ui.TEXT_ROW_TITLE, ThemeColorPolicy.subText(context));
            category.addView(value, LayoutPolicy.rowGapParams(context, Ui.ROW_GAP));
            ImageView chevron = ImageViewPolicy.chevron(context, ThemeColorPolicy.subText(context));
            LinearLayout.LayoutParams chevronParams = LayoutPolicy.squareParams(context, Ui.CHEVRON_SIZE);
            chevronParams.setMarginStart(DimensionPolicy.pixels(context, 6));
            category.addView(chevron, chevronParams);
            ViewPolicy.makeClickable(category, context, () -> chooseCategory(phrase));
            category.setContentDescription("设置常用语分类 " + phrase.text());
            block.addView(category, LayoutPolicy.matchWidthWrapParams());
        }
        return new ReorderList.Row(block, LayoutPolicy.matchWidthWrapParams(), null, line, position ->
            line.setContentDescription(ReorderPolicy.positionDescription(position) + "，" + phrase.text()
                + (phrase.note().isEmpty() ? "" : "，备注：" + phrase.note()) + "，点按修改，长按拖动排序"));
    }

    /** 拖动落位后落盘：整份列表的新位次交给共享存储，失败就提示并重读，列表回到存着的顺序。 */
    private void movePhrase(CommonPhrasesStore.Phrase phrase, int index) {
        HostTask.run(this, context -> CommonPhrasesStore.move(context, phrase.id(), index), result -> {
            if (result != null && result.ok()) apply(result);
            else {
                MsToast.show(requireContext(),
                    result == null ? CommonPhrasesStore.failureMessage("") : result.failure());
                reload();
            }
        });
    }

    private void editCategory(@Nullable CommonPhrasesStore.Category category) {
        InputDialog dialog = new InputDialog(requireContext(), category == null ? "添加分类" : "修改分类名称",
            "名称最多 20 字，不能与已有分类或全部、未分类、不展开重名");
        EditText name = dialog.addField("分类名称", category == null ? "" : category.name(), 0);
        name.setContentDescription("常用语分类名称");
        dialog.setPrimary("保存", values -> HostTask.run(this, context -> category == null
            ? CommonPhrasesStore.addCategory(context, values.get(0))
            : CommonPhrasesStore.renameCategory(context, category.id(), values.get(0)), this::apply));
        dialog.show();
    }

    private void manageCategory(CommonPhrasesStore.Category category) {
        new OptionSheet(requireContext(), category.name(), "删除分类会保留常用语，并将它们移为未分类")
            .option("修改名称", false, () -> editCategory(category))
            .destructive("删除分类", () -> HostTask.run(this,
                context -> CommonPhrasesStore.removeCategory(context, category.id()), this::apply)).show();
    }

    private void chooseCategory(CommonPhrasesStore.Phrase phrase) {
        if (document == null) return;
        OptionSheet sheet = new OptionSheet(requireContext(), "常用语分类", null);
        sheet.option("未分类", phrase.category().isEmpty(), () -> setCategory(phrase, ""));
        for (CommonPhrasesStore.Category category : document.categories()) {
            sheet.option(category.name(), phrase.category().equals(category.id()), () -> setCategory(phrase, category.id()));
        }
        sheet.show();
    }

    private void setCategory(CommonPhrasesStore.Phrase phrase, String category) {
        HostTask.run(this, context -> CommonPhrasesStore.categorize(context, phrase.id(), category), this::apply);
    }

    private void chooseExpandedCategory() {
        if (document == null) return;
        OptionSheet sheet = new OptionSheet(requireContext(), "默认展开", "选择不展开时，点分类标题再查看内容");
        String selected = document.expandedCategory();
        sheet.option("全部", selected.equals("all"), () -> setExpandedCategory("all"));
        sheet.option("不展开", selected.isEmpty(), () -> setExpandedCategory(""));
        for (CommonPhrasesStore.Category category : document.categories()) {
            sheet.option(category.name(), selected.equals(category.id()), () -> setExpandedCategory(category.id()));
        }
        sheet.show();
    }

    private void setExpandedCategory(String category) {
        HostTask.run(this, context -> CommonPhrasesStore.setExpandedCategory(context, category), this::apply);
    }

    private void remove(CommonPhrasesStore.Phrase phrase) {
        HostTask.run(this, context -> CommonPhrasesStore.remove(context, phrase.id()), result -> {
            apply(result);
            if (result != null && result.ok()) MsToast.show(requireContext(), "已删除");
        });
    }

    private void showAddDialog() {
        CommonPhrasesStore.Document current = document;
        if (current != null && current.ownCount() >= CommonPhrasesStore.MAX_OWN_PHRASES) {
            MsToast.show(requireContext(), CommonPhrasesStore.failureMessage("common_phrases_limit"));
            return;
        }
        showTextDialog("添加常用语", null, null, "添加", this::add);
    }

    private void showEditDialog(CommonPhrasesStore.Phrase phrase) {
        showTextDialog("修改常用语", phrase.text(), phrase.note(), "保存", (text, note) -> {
            if (!text.equals(phrase.text()) || !note.equals(phrase.note())) replace(phrase, text, note);
        });
    }

    /** 添加和修改共用的输入框：正文和备注各最多 1000 字，不合规时确认按钮不可点。 */
    private void showTextDialog(String title, @Nullable String initial, @Nullable String initialNote, String primary,
            java.util.function.BiConsumer<String, String> action) {
        InputDialog dialog = new InputDialog(requireContext(), title, "正文与备注各最多 1000 字，备注仅本机显示，不会插入");
        EditText field = dialog.addField("输入常用语", initial,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setContentDescription("常用语正文");
        // 常用语可以多行：换成多行输入框，高度随内容长到 6 行。
        ViewPolicy.setSingleLine(field, false);
        ViewPolicy.setMinLines(field, 3);
        ViewPolicy.setMaxLines(field, 6);
        ViewPolicy.setTopStart(field);
        int padding = DimensionPolicy.pixels(requireContext(), 10);
        int horizontal = DimensionPolicy.pixels(requireContext(), 12);
        ViewPolicy.setPadding(field, horizontal, padding, horizontal, padding);
        ViewGroup.LayoutParams params = field.getLayoutParams();
        if (params != null) {
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            field.setLayoutParams(params);
        }
        EditText note = dialog.addField("备注（可选，清空即可删除）", initialNote,
            InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        note.setContentDescription("常用语备注");
        ViewPolicy.setSingleLine(note, false);
        ViewPolicy.setMinLines(note, 2);
        ViewPolicy.setMaxLines(note, 2);
        ViewPolicy.setTopStart(note);
        ViewPolicy.setPadding(note, horizontal, padding, horizontal, padding);
        ViewGroup.LayoutParams noteParams = note.getLayoutParams();
        noteParams.height = ViewGroup.LayoutParams.WRAP_CONTENT;
        note.setLayoutParams(noteParams);
        dialog.setValidator(values -> CommonPhrasesStore.validText(values.get(0))
            && CommonPhrasesStore.validNote(values.get(1)));
        dialog.setPrimary(primary, values -> action.accept(values.get(0), values.get(1)));
        dialog.show();
    }

    private void replace(CommonPhrasesStore.Phrase phrase, String text, String note) {
        HostTask.run(this, context -> CommonPhrasesStore.replace(context, phrase.id(), text, note), result -> {
            apply(result);
            if (result != null && result.ok()) MsToast.show(requireContext(), "已修改");
        });
    }

    private void add(String text, String note) {
        HostTask.run(this, context -> CommonPhrasesStore.add(context, text, note), result -> {
            apply(result);
            if (result != null && result.ok()) MsToast.show(requireContext(), "已添加");
        });
    }
}
