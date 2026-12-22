/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cms.migration.web.internal.migration.fragment;

import com.liferay.cms.migration.web.internal.migration.CMSMigrationContext;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationLayoutUtil;
import com.liferay.cms.migration.web.internal.migration.CMSMigrationReport;
import com.liferay.cms.migration.web.internal.migration.reference.JournalArticleTagRewriter;
import com.liferay.cms.migration.web.internal.migration.reference.ModelCallRewriter;
import com.liferay.cms.migration.web.internal.migration.reference.ServiceCallRewriter;
import com.liferay.fragment.model.FragmentEntry;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.journal.model.JournalArticle;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * @author Albert Gomes Cabral
 */
public class FragmentEntryMigrator {

	public FragmentEntryMigrator(
		FragmentEntryLinkLocalService fragmentEntryLinkLocalService,
		FragmentEntryLocalService fragmentEntryLocalService,
		GroupLocalService groupLocalService,
		ModelCallRewriter modelCallRewriter,
		ServiceCallRewriter serviceCallRewriter) {

		_fragmentEntryLinkLocalService = fragmentEntryLinkLocalService;
		_fragmentEntryLocalService = fragmentEntryLocalService;
		_groupLocalService = groupLocalService;
		_modelCallRewriter = modelCallRewriter;
		_serviceCallRewriter = serviceCallRewriter;
	}

	public void migrate(CMSMigrationContext cmsMigrationContext) {
		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();
		Map<FragmentEntry, Integer> layoutsCounts = new LinkedHashMap<>();

		for (Map.Entry<Long, String> entry : _descriptions.entrySet()) {
			FragmentEntryLink fragmentEntryLink =
				_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
					entry.getKey());

			if (fragmentEntryLink == null) {
				continue;
			}

			try {
				_migrate(
					cmsMigrationContext, entry.getValue(), fragmentEntryLink,
					layoutsCounts);
			}
			catch (Exception exception) {
				cmsMigrationReport.addError(
					StringBundler.concat(
						"Unable to migrate the fragment ",
						_getFragmentEntryLinkLabel(fragmentEntryLink),
						" on the page ", entry.getValue(), ": ",
						exception.getMessage()));
			}
		}

		for (Map.Entry<FragmentEntry, Integer> entry :
				layoutsCounts.entrySet()) {

			int layoutsCount = entry.getValue();

			if (layoutsCount == 0) {
				continue;
			}

			String layoutsLabel = layoutsCount + " pages";

			if (layoutsCount == 1) {
				layoutsLabel = "1 page";
			}

			FragmentEntry fragmentEntry = entry.getKey();

			if (_isSharedWithOtherSites(fragmentEntry)) {
				cmsMigrationReport.addWarning(
					StringBundler.concat(
						"The fragment ", _getFragmentEntryLabel(fragmentEntry),
						" is shared with other sites, so it was changed only ",
						"on ", layoutsLabel,
						" to display the migrated web content articles, and ",
						"it must be reviewed because propagating it reverts ",
						"that change"));

				continue;
			}

			cmsMigrationReport.addWarning(
				StringBundler.concat(
					"The fragment ", _getFragmentEntryLabel(fragmentEntry),
					" displayed web content articles with their Web Content ",
					"templates and was changed to display the migrated web ",
					"content articles on ", layoutsLabel,
					", so it must be reviewed"));
		}

		_descriptions.clear();
		_htmls.clear();
	}

	public void registerLayout(Layout layout) {
		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), layout.getPlid())) {

			String html = fragmentEntryLink.getHtml();

			if (fragmentEntryLink.isTypePortlet() || Validator.isNull(html) ||
				(!html.contains("liferay_journal") &&
				 !html.contains(JournalArticleTagRewriter.VARIABLE_NAME))) {

				continue;
			}

			_descriptions.put(
				fragmentEntryLink.getFragmentEntryLinkId(),
				CMSMigrationLayoutUtil.getDescription(layout));
			_htmls.put(fragmentEntryLink.getFragmentEntryLinkId(), html);
		}
	}

	private void _addWarnings(
		CMSMigrationReport cmsMigrationReport, Set<String> entries,
		String messagePrefix, String script) {

		Set<String> changedMethodNames =
			_modelCallRewriter.getChangedMethodNames(
				JournalArticle.class.getName(), entries, script);

		if (SetUtil.isNotEmpty(changedMethodNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
					StringUtil.merge(
						changedMethodNames, StringPool.COMMA_AND_SPACE),
					" on web content articles, which returns a different ",
					"value for object entries, so it must be reviewed"));
		}

		Set<String> unsupportedMethodNames =
			_modelCallRewriter.getUnsupportedMethodNames(
				JournalArticle.class.getName(), entries, script);

		if (SetUtil.isNotEmpty(unsupportedMethodNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
					StringUtil.merge(
						unsupportedMethodNames, StringPool.COMMA_AND_SPACE),
					" on web content articles, which object entries do not ",
					"support, so it must be adapted to object entries"));
		}

		Set<String> unsupportedServiceCalls =
			_serviceCallRewriter.getUnsupportedServiceCalls(script);

		if (SetUtil.isNotEmpty(unsupportedServiceCalls)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "calls ",
					StringUtil.merge(
						unsupportedServiceCalls, StringPool.COMMA_AND_SPACE),
					", which has no replacement for object entries, so it ",
					"must be adapted to object entries"));
		}

		Set<String> customServiceClassNames =
			_serviceCallRewriter.getCustomServiceClassNames(script);

		if (SetUtil.isNotEmpty(customServiceClassNames)) {
			cmsMigrationReport.addWarning(
				StringBundler.concat(
					messagePrefix, "uses the custom service ",
					StringUtil.merge(
						customServiceClassNames, StringPool.COMMA_AND_SPACE),
					", so it must be reviewed"));
		}
	}

	private String _getFragmentEntryLabel(FragmentEntry fragmentEntry) {
		return StringBundler.concat(
			"\"", fragmentEntry.getName(), "\" (",
			fragmentEntry.getFragmentEntryKey(), ")");
	}

	private String _getFragmentEntryLinkLabel(
		FragmentEntryLink fragmentEntryLink) {

		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if (fragmentEntry == null) {
			return String.valueOf(fragmentEntryLink.getFragmentEntryLinkId());
		}

		return _getFragmentEntryLabel(fragmentEntry);
	}

	private boolean _isPropagated(FragmentEntryLink fragmentEntryLink) {
		return !Objects.equals(
			fragmentEntryLink.getHtml(),
			_htmls.get(fragmentEntryLink.getFragmentEntryLinkId()));
	}

	private boolean _isSharedWithOtherSites(FragmentEntry fragmentEntry) {
		Group group = _groupLocalService.fetchGroup(fragmentEntry.getGroupId());

		if ((group != null) && (group.isCompany() || group.isDepot())) {
			return true;
		}

		return false;
	}

	private void _migrate(
			CMSMigrationContext cmsMigrationContext, String description,
			FragmentEntryLink fragmentEntryLink,
			Map<FragmentEntry, Integer> layoutsCounts)
		throws Exception {

		CMSMigrationReport cmsMigrationReport =
			cmsMigrationContext.getCMSMigrationReport();

		FragmentEntry fragmentEntry = fragmentEntryLink.fetchFragmentEntry();

		if (fragmentEntry == null) {
			String messagePrefix = StringBundler.concat(
				"The fragment ", fragmentEntryLink.getFragmentEntryLinkId(),
				" on the page ", description, StringPool.SPACE);

			if (_migrateFragmentEntryLink(
					cmsMigrationContext, fragmentEntryLink, messagePrefix)) {

				cmsMigrationReport.addWarning(
					StringBundler.concat(
						messagePrefix, "displayed web content articles with ",
						"their Web Content templates and was changed to ",
						"display the migrated web content articles, so it ",
						"must be reviewed"));
			}

			return;
		}

		if (layoutsCounts.putIfAbsent(fragmentEntry, 0) == null) {
			try {
				_migrateFragmentEntry(cmsMigrationContext, fragmentEntry);
			}
			catch (Exception exception) {
				cmsMigrationReport.addWarning(
					StringBundler.concat(
						"Unable to update the fragment ",
						_getFragmentEntryLabel(fragmentEntry),
						", so only the pages that use it were changed: ",
						exception.getMessage()));
			}

			fragmentEntryLink =
				_fragmentEntryLinkLocalService.getFragmentEntryLink(
					fragmentEntryLink.getFragmentEntryLinkId());
		}

		if (_isPropagated(fragmentEntryLink) ||
			_migrateFragmentEntryLink(
				cmsMigrationContext, fragmentEntryLink, null)) {

			layoutsCounts.merge(fragmentEntry, 1, Integer::sum);
		}
	}

	private void _migrateFragmentEntry(
			CMSMigrationContext cmsMigrationContext,
			FragmentEntry fragmentEntry)
		throws Exception {

		String html = _rewrite(
			cmsMigrationContext, fragmentEntry.getHtml(),
			StringBundler.concat(
				"The fragment ", _getFragmentEntryLabel(fragmentEntry),
				StringPool.SPACE));

		if ((html == null) || _isSharedWithOtherSites(fragmentEntry)) {
			return;
		}

		_fragmentEntryLocalService.updateFragmentEntry(
			cmsMigrationContext.getUserId(), fragmentEntry.getFragmentEntryId(),
			fragmentEntry.getFragmentCollectionId(), fragmentEntry.getName(),
			fragmentEntry.getCss(), html, fragmentEntry.getJs(),
			fragmentEntry.isCacheable(), fragmentEntry.getConfiguration(),
			fragmentEntry.getIcon(), fragmentEntry.getPreviewFileEntryId(),
			fragmentEntry.isReadOnly(), fragmentEntry.getTypeOptions(),
			WorkflowConstants.STATUS_APPROVED);
	}

	private boolean _migrateFragmentEntryLink(
		CMSMigrationContext cmsMigrationContext,
		FragmentEntryLink fragmentEntryLink, String messagePrefix) {

		String html = _rewrite(
			cmsMigrationContext, fragmentEntryLink.getHtml(), messagePrefix);

		if (html == null) {
			return false;
		}

		fragmentEntryLink.setHtml(html);
		fragmentEntryLink.setLastPropagationDate(new Date());

		_fragmentEntryLinkLocalService.updateFragmentEntryLink(
			fragmentEntryLink);

		return true;
	}

	private String _rewrite(
		CMSMigrationContext cmsMigrationContext, String html,
		String messagePrefix) {

		JournalArticleTagRewriter.Result result =
			_journalArticleTagRewriter.rewrite(
				_serviceCallRewriter.rewrite(null, html));

		Set<String> entries = new LinkedHashSet<>();

		for (String entry : result.getEntries()) {
			if (entry.matches("\\w+")) {
				entries.add(entry);
			}
		}

		String script = _serviceCallRewriter.removeUnusedServiceVariables(
			html,
			_modelCallRewriter.rewrite(
				JournalArticle.class.getName(), entries, result.getScript()));

		if (!html.equals(script) && (messagePrefix != null)) {
			_addWarnings(
				cmsMigrationContext.getCMSMigrationReport(), entries,
				messagePrefix, script);
		}

		script = _journalArticleTagRewriter.setTemplateEntryIds(
			cmsMigrationContext.getDefaultTemplateEntryIds(), script,
			cmsMigrationContext.getTemplateEntryIds());

		if (html.equals(script)) {
			return null;
		}

		return script;
	}

	private final Map<Long, String> _descriptions = new LinkedHashMap<>();
	private final FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;
	private final FragmentEntryLocalService _fragmentEntryLocalService;
	private final GroupLocalService _groupLocalService;
	private final Map<Long, String> _htmls = new HashMap<>();
	private final JournalArticleTagRewriter _journalArticleTagRewriter =
		new JournalArticleTagRewriter();
	private final ModelCallRewriter _modelCallRewriter;
	private final ServiceCallRewriter _serviceCallRewriter;

}